package com.bookcranezo.ui.customerhome

import android.app.Application
import com.bookcranezo.api.isRequestCallSuspendSuccess
import com.bookcranezo.core.BaseViewModel
import com.bookcranezo.repository.Repository
import com.bookcranezo.ui.booking.model.BookingChoice
import com.bookcranezo.ui.customerhome.model.CustomerHome
import com.bookcranezo.ui.customerhome.model.CustomerHomeState
import com.bookcranezo.utils.AppMethods
import com.bookcranezo.utils.SessionManager
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Customer Home: everything on it comes from POST /home/customer. The last answer is cached so Home shows at once. */
@HiltViewModel
class CustomerHomeViewModel @Inject constructor(
    var app: Application,
    var repo: Repository,
    var sm: SessionManager
) : BaseViewModel(app) {

    private companion object {
        const val CACHE_KEY = "customer_home_cache"
        const val TYPES_CACHE_KEY = "customer_home_crane_types"
    }

    private val gson = Gson()

    private val _uiState = MutableStateFlow(
        CustomerHomeState(
            home = sm.getData(CACHE_KEY, "").takeIf { it.isNotEmpty() }
                ?.let { runCatching { gson.fromJson(it, CustomerHome::class.java) }.getOrNull() },
            craneTypes = sm.getData(TYPES_CACHE_KEY, "").takeIf { it.isNotEmpty() }
                ?.let { runCatching { gson.fromJson(it, Array<BookingChoice>::class.java).toList() }.getOrNull() }
                .orEmpty()
        )
    )
    val uiState: StateFlow<CustomerHomeState> = _uiState.asStateFlow()

    /** Called when Home opens and when the app returns to the foreground. */
    fun refresh() {
        loadCraneTypes()
        runWhenOnline {
            repo.customerHome(AppMethods.getToken(sm)).isRequestCallSuspendSuccess(
                success = { r ->
                    // Always what the last answer contained: old banners do not stay
                    r?.data?.let { home ->
                        sm.setData(CACHE_KEY, gson.toJson(home))
                        _uiState.update { it.copy(home = home, loaded = true) }
                    }
                },
                failure = { _, _, _ -> _uiState.update { it.copy(loaded = true) } }
            )
        }
    }

    /** The same list as step 1 of Book a Crane. If it fails, Home simply does not show the row. */
    private fun loadCraneTypes() {
        runWhenOnline {
            repo.bookingOptionsApi(AppMethods.getToken(sm)).isRequestCallSuspendSuccess(
                success = { r ->
                    r?.data?.crane_types?.let { types ->
                        sm.setData(TYPES_CACHE_KEY, gson.toJson(types))
                        _uiState.update { it.copy(craneTypes = types) }
                    }
                }
            )
        }
    }
}
