package com.bookcranezo.api

import android.app.Activity
import android.util.Log
import com.bookcranezo.utils.AppMethods
import com.bookcranezo.utils.CLog
import com.bookcranezo.utils.objects.AppDialogType
import com.bookcranezo.utils.objects.SessionManagerEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException

/**
 * Function that executes the given function on Dispatchers.IO context and switch to Dispatchers.Main context when an error occurs
 * @param callFunction is the function that is returning the wanted object. It must be a suspend function. Eg:
 * override suspend fun loginUser(body: LoginUserBody, emitter: RemoteErrorEmitter): LoginUserResponse? = safeApiCall( { authApi.loginUser(body)} , emitter)
 * @param emitter is the interface that handles the error messages. The error messages must be displayed on the MainThread, or else they would throw an Exception.
 */


@Suppress("UNCHECKED_CAST")
suspend inline fun <T> safeApiCall(
    // 409 is "logged in on another device" for the auth APIs, but a plain validation answer for others
    conflictAsError: Boolean = false,
    crossinline callFunction: suspend () -> Response<T>
): Resource<T?> {
    try {
        val myObject = withContext(Dispatchers.IO) {
            callFunction.invoke()
        }
        CLog.e("TAG", "safeMultiApiCalls: body " + myObject.isSuccessful)
        CLog.e("TAG", "safeMultiApiCalls: url " + myObject.raw().request.url)
        CLog.e("TAG", "safeMultiApiCalls: Response " + myObject)
        var message =
            AppMethods.handleResponse(myObject.errorBody()?.string() ?: "Some Exception Occurred")
        return if (myObject.isSuccessful) {
            Resource.Success(myObject.body() as T)
        } else if (myObject.code() == Error.Companion.UN_AUTHORISED_ERROR) {
            Resource.UnAuthorised(myObject.body(), ErrorType.SESSION_EXPIRED, message.ifBlank { myObject.message() })
        } else if (myObject.code() == Error.Companion.ACCOUNT_BLOCKED && accountBlocked(message)) {
            // only a blocked / deactivated / deleted account signs the user out
            Resource.BlockOrDelete(myObject.body(), ErrorType.ACCOUNT_BLOCKED, message)
        } else {
            // 409 ("already booked", "already paid"...) and other 403s ("documents not verified yet",
            // "not allowed") are normal messages for the screen, never a logout

            Resource.Error(
                myObject.body(),
                ErrorType.UNKNOWN,
                message
            )
        }

    } catch (e: Exception) {
        e.printStackTrace()
        // a network problem is normal; anything else is a bug worth seeing in Crashlytics
        if (e !is IOException && e !is HttpException && e !is kotlinx.coroutines.CancellationException) {
            com.bookcranezo.utils.CrashReporter.record(e)
        }
        when (e) {
            is HttpException -> {
                Log.e("TAG", "HttpException :${e} ")
                return if (e.code() == Error.Companion.UN_AUTHORISED_ERROR) {
                    val error = Error().apply {
                        message = Error.Companion.SESSION_EXPIRE
                    }
                    Resource.UnAuthorised(null, ErrorType.SESSION_EXPIRED, "")

                } else {
                    val body = e.response()?.errorBody()
                    Resource.Error(null, ErrorType.UNKNOWN, "")
                }
            }

            is SocketTimeoutException -> {
                return Resource.Error(null, ErrorType.TIMEOUT, "")
            }

            is IOException -> {
                return Resource.Error(null, ErrorType.NETWORK, "")
            }

            is ConnectException -> {
                return Resource.Error(null, ErrorType.SERVER_ERROR, "")
            }

            is ClassCastException -> {
                return Resource.Error(null, ErrorType.CLASS_CAST_EXCEPTION, "")
            }

            else -> {
                return Resource.Error(null, ErrorType.UNKNOWN, e.toString())
            }
        }
    }
}

/** The server's 403 for an account that can no longer be used (other 403s are normal errors) */
fun accountBlocked(message: String?): Boolean =
    Regex("deactivated|blocked|deleted|suspended", RegexOption.IGNORE_CASE).containsMatchIn(message.orEmpty())

suspend fun <T> Resource<T>?.isRequestCallSuspendSuccess(
    activity: Activity? = null,
    success: suspend (T) -> Unit = {},
    failure: suspend (T?, ErrorType, String?) -> Unit = { _, _, _ -> },
    unAuthorised: suspend (T?, ErrorType, String?) -> Unit = { _, _, _ -> }
) {
    val resData = this

    if (this is Resource.Success<*>) {
        if (isRequestSuccess(this.data as ApiResult<*>)) {
            success(resData?.data as T)
            Log.e("TAG", "isRequestCallSuspendSuccess: api success ")
        } else {
            failure(resData?.data, resData?.errorType ?: ErrorType.UNKNOWN, resData?.message ?: "")
        }
    } else if (this is Resource.Error<*>) {
        failure(resData?.data, resData?.errorType!!, resData.message ?: "")
    } else if (this is Resource.UnAuthorised<*>) {
        // The token refresh (see AppModule.TokenAuthenticator) already ran and did not help
        failure(resData?.data, resData?.errorType ?: ErrorType.SESSION_EXPIRED, resData?.message ?: "")
    } else if (this is Resource.Logout<*>) {
        SessionManagerEvent.show(
            resData.message ?: "Some Exception Occurred",
            AppDialogType.SESSION_EXPIRED
        )
    } else if (this is Resource.BlockOrDelete<*>) {
        SessionManagerEvent.show(
            resData.message ?: "Some Exception Occurred",
            AppDialogType.SESSION_EXPIRED
        )
    } else {
        failure(resData?.data, resData?.errorType!!, resData.message ?: "")
    }
}

private fun isRequestSuccess(receivedData: ApiResult<*>?): Boolean {
    Log.e("TAG", "isRequestSuccess() called with: receivedData = $receivedData")
    return receivedData != null
//    return receivedData.status == 1
}