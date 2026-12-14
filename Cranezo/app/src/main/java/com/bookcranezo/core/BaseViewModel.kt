package com.bookcranezo.core

import android.Manifest
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.annotation.RequiresPermission
import androidx.annotation.StringRes
import com.bookcranezo.R
import com.bookcranezo.utils.LocaleHelper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.bookcranezo.interfaces.BannerEvent
import com.bookcranezo.interfaces.SnackbarStatus
import com.bookcranezo.utils.networkCheck.NetNotice
import com.bookcranezo.utils.networkCheck.NetNoticeEvent
import com.bookcranezo.utils.networkCheck.NetNoticeType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

// Keep your imports the same

abstract class BaseViewModel(application: Application) : AndroidViewModel(application) {

    val networkLiveData = MutableSharedFlow<Boolean>()
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _networkAlerts = MutableSharedFlow<NetworkState>()
    val networkAlerts = _networkAlerts.asSharedFlow()

    private val _netNoticeEvents = MutableSharedFlow<NetNoticeEvent>(extraBufferCapacity = 1)
    val netNoticeEvents: SharedFlow<NetNoticeEvent> = _netNoticeEvents

    private val _isUiBlocked = MutableLiveData(false)
    val isUiBlocked: LiveData<Boolean> = _isUiBlocked

    private val _bannerEvents = MutableSharedFlow<BannerEvent>(extraBufferCapacity = 1)
    val bannerEvents: SharedFlow<BannerEvent> = _bannerEvents

    fun setIsLoading(isLoading: Boolean?) {
        this._isLoading.postValue(isLoading)
    }

    /**
     * Text of a string resource in the language the user chose. ViewModels use this because the
     * application context itself doesn't carry the chosen language.
     */
    protected fun string(@StringRes id: Int, vararg args: Any): String =
        LocaleHelper.wrap(getApplication()).getString(id, *args)

    protected fun showNetNoticeOffline() {
        _netNoticeEvents.tryEmit(
            NetNoticeEvent.Show(
                NetNotice(
                    NetNoticeType.Offline,
                    string(R.string.net_offline_banner)
                )
            )
        )
    }


    fun showError(msg: String, autoHideMs: Long = 1000L, blockUi: Boolean = false) =
        showBanner(msg, SnackbarStatus.error, autoHideMs, blockUi)

    fun showSuccess(msg: String? = "", autoHideMs: Long = 1000L, blockUi: Boolean = false) =
        showBanner(msg.toString(), SnackbarStatus.success, autoHideMs, blockUi)


    protected fun showBanner(
        message: String,
        status: SnackbarStatus,
        autoHideMs: Long = 1000L,
        blockUi: Boolean = false
    ) {
        _bannerEvents.tryEmit(BannerEvent.Show(message, status, autoHideMs))

        if (blockUi) {
            _isUiBlocked.postValue(true)
            viewModelScope.launch {
                delay(autoHideMs)
                _isUiBlocked.postValue(false)
            }


        }
    }

    private var lastNoticeType: NetNoticeType? = null
    private var networkCallJob: Job? = null
    var cancelNetworkRequest: Boolean = false

    fun validateNetwork(onNetworkConnected: (suspend () -> Unit)? = null) {
        // cancel any previous run
        networkCallJob?.cancel()
        cancelNetworkRequest = false

        networkCallJob = viewModelScope.launch {
            val result = pollNetworkUntilGoodOrCanceled()
            if (result !is NetworkState.NoConnection && isActive) {
                onNetworkConnected?.invoke()
            }
        }
    }

    /**
     * Runs [block] once the network is up, and again if the connection drops mid-call.
     * Each call has its own job: two loads started together (e.g. a summary and a list)
     * must not cancel each other, which validateNetwork() does to its previous run.
     */
    fun runWhenOnline(block: suspend () -> Unit) {
        viewModelScope.launch {
            while (isActive) {
                // waits only while there is no network at all; a slow network still makes the call
                if (pollNetworkUntilGoodOrCanceled() is NetworkState.NoConnection) return@launch
                try {
                    block()
                    break // success
                } catch (e: java.io.IOException) {
                    // network dropped mid-call → show offline, wait a moment for the connection and try again
                    showNetNoticeOffline()
                    delay(2000)
                }
            }
        }
    }


    private suspend fun pollNetworkUntilGoodOrCanceled(): NetworkState {
        var state = currentNetworkState()
        _networkAlerts.emit(state)

        // Waits only while there is no usable network. A slow network (or one Android has not
        // "validated" yet, common right after the phone wakes up) does not block API calls.
        while (coroutineContext.isActive && !cancelNetworkRequest && state is NetworkState.NoConnection) {
            delay(2000)
            state = currentNetworkState()
            _networkAlerts.emit(state)
        }

        if (cancelNetworkRequest) {
            networkCallJob?.cancel()
            cancelNetworkRequest = false
        }
        return state
    }
    fun onUserDismissNetNotice() {
        // allow banner to show again next time we evaluate network state
        lastNoticeType = null
        // also tell UI to hide now (in case it isn't already)
        _netNoticeEvents.tryEmit(NetNoticeEvent.Dismiss)
    }

    private fun currentNetworkState(): NetworkState {
        val cm = getApplication<Application>()
            .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps =
            network?.let { cm.getNetworkCapabilities(it) } ?: return NetworkState.NoConnection

        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return NetworkState.NoConnection
        // Not validated yet (just woke up, captive portal check, VPN / private DNS): still try the call
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return NetworkState.SlowConnection

        // Android's bandwidth numbers are rough estimates (often low on mobile data): only a really
        // poor link counts as slow, and slow is only a hint for the banner, never a reason to wait
        val down = caps.linkDownstreamBandwidthKbps
        val up = caps.linkUpstreamBandwidthKbps
        return if (down in 1 until 150 || up in 1 until 50) NetworkState.SlowConnection else NetworkState.GoodConnection
    }
}

sealed class NetworkState {
    object NoConnection : NetworkState()
    object SlowConnection : NetworkState()
    object GoodConnection : NetworkState()

}

/*
abstract class BaseViewModel(application: Application) : AndroidViewModel(application) {

    val networkLiveData = MutableSharedFlow<Boolean>()
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading


    private val _networkAlerts = MutableSharedFlow<NetworkState>()
    val networkAlerts = _networkAlerts.asSharedFlow()

    var cancelNetworkRequest = false
    private var networkCallJob: Job? = null


    fun setIsLoading(isLoading: Boolean?) {
        Log.e("TAG", "setIsLoading: value ->${isLoading} ")
        this._isLoading.postValue(isLoading)
    }

    fun validateNetwork(onNetworkConnected: suspend () -> Unit) {
        try {
            networkCallJob = viewModelScope.launch {
                testNetwork()
                if (isActive) {
                    onNetworkConnected()
                }
            }
        } catch (e: TimeoutCancellationException) {
            // Handle timeout
        }
    }

    private suspend fun testNetwork() {
        val connectivityManager = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork
        val networkCapabilities = network?.let { connectivityManager.getNetworkCapabilities(it) }

        val networkState = when {
            networkCapabilities == null -> {
                NetworkState.NoConnection
            }
            !networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> {
                NetworkState.NoConnection
            }
            !networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> {
                // Additional check for internet validation capability
                NetworkState.NoConnection
            }
            else -> {
                val downSpeed = networkCapabilities.linkDownstreamBandwidthKbps
                val upSpeed = networkCapabilities.linkUpstreamBandwidthKbps

                when {
                    downSpeed < 1000 || upSpeed < 500 -> {
                        NetworkState.SlowConnection
                    }
                    else -> {
                        NetworkState.GoodConnection
                    }
                }
            }
        }

        _networkAlerts.emit(networkState)

        if ((networkState == NetworkState.NoConnection || networkState == NetworkState.SlowConnection) && !cancelNetworkRequest) {
            delay(2000)
            testNetwork()
        } else if (cancelNetworkRequest) {
            networkCallJob?.cancel()
            cancelNetworkRequest = false
        }

    }



}

sealed class NetworkState {
    object NoConnection : NetworkState()
    object SlowConnection : NetworkState()
    object GoodConnection : NetworkState()
}*/


/*
abstract class BaseViewModel(application: Application) : AndroidViewModel(application) {

    val networkLiveData = MutableSharedFlow<Boolean>()
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading


    private val _networkAlerts = MutableSharedFlow<Boolean>()
    val networkAlerts = _networkAlerts.asSharedFlow()

    var cancelNetworkRequest = false
    private var networkCallJob: Job? = null


    fun setIsLoading(isLoading: Boolean?) {
        Log.e("TAG", "setIsLoading: value -> ${isLoading} ", )
        this._isLoading.postValue(isLoading)
    }


    init {
    }



    fun validateNetwork(onNetworkConnected: suspend () -> Unit) {
        networkCallJob = viewModelScope.launch {
            testNetwork()
            if (isActive) {
                onNetworkConnected()
            }
        }

    }

    private suspend fun testNetwork() {
        val isConnected = getApplication<Application>().isNetworkAvailable().not()
        _networkAlerts.emit(isConnected)
        if (isConnected && cancelNetworkRequest.not()) {
            delay(timeMillis = 2000)
            testNetwork()
        } else if (cancelNetworkRequest) {
            networkCallJob?.cancel()
            cancelNetworkRequest = false
        }
    }


}*/
