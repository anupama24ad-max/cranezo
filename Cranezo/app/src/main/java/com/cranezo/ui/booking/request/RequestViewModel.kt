package com.cranezo.ui.booking.request

import android.app.Application
import com.cranezo.R
import com.cranezo.api.isRequestCallSuspendSuccess
import com.cranezo.core.BaseViewModel
import com.cranezo.repository.Repository
import com.cranezo.utils.AppMethods
import com.cranezo.utils.SessionManager
import com.google.gson.Gson
import com.google.gson.JsonElement
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import javax.inject.Inject

data class RequestUiState(
    val estimate: RequestEstimate? = null,
    val estimating: Boolean = false,
    val estimateFailed: Boolean = false,
    val request: CraneRequestView? = null,
    // the server was asked for the running request (so "nothing running" is known, not just "still loading")
    val activeChecked: Boolean = false,
    val busy: Boolean = false,
    // "No crane found" was sent to the team
    val sentToTeam: Boolean = false,
    // Razorpay: an order waiting to be opened in Checkout, and which booking it is for
    val pendingOrder: PayOrder? = null,
    val payingBookingId: String? = null,
    // the final payment went through: the booking screens show "Payment Successful"
    val finalPaidBookingId: String? = null,
    // a tip for the operator was paid: the paid screen reloads and says thank you
    val tipPaidBookingId: String? = null,
    // "paid" / "checking" while the server confirms a Checkout result
    val confirming: String? = null,
    // an advance or balance was paid on this screen stack: Back now goes Home
    val paidNow: Boolean = false,
    // owner side
    val ownerList: OwnerRequestList? = null,
    val ownerLoaded: Boolean = false,
    val acceptedBookingId: String? = null
)

/** Rapido-style booking: estimate, send, raise, pay advance (customer) and accept (owner). */
@HiltViewModel
class RequestViewModel @Inject constructor(
    var app: Application,
    var repo: Repository,
    var sm: SessionManager
) : BaseViewModel(app) {

    private val _ui = MutableStateFlow(RequestUiState())
    val ui: StateFlow<RequestUiState> = _ui.asStateFlow()
    private val gson = Gson()

    private fun headers() = AppMethods.getToken(sm)

    private fun fail(message: String?) =
        showError(message?.takeIf { it.isNotBlank() } ?: string(R.string.crane_msg_generic_error), autoHideMs = 3000L)

    private fun <T> parse(data: JsonElement?, cls: Class<T>): T? =
        if (data == null || data.isJsonNull) null else runCatching { gson.fromJson(data, cls) }.getOrNull()

    /** POST and hand back the data; [quiet] calls (polling) never show errors */
    private fun post(
        path: String,
        body: JSONObject,
        busy: Boolean = true,
        quiet: Boolean = false,
        success: Boolean = false,
        onFail: (String?) -> Unit = {},
        onData: (JsonElement?) -> Unit
    ) {
        if (busy) _ui.update { it.copy(busy = true) }
        runWhenOnline {
            repo.financePost(path, headers(), body).isRequestCallSuspendSuccess(
                success = { r ->
                    _ui.update { it.copy(busy = false) }
                    if (success) r?.message?.let { showSuccess(it, autoHideMs = 2500L) }
                    onData(r?.data)
                },
                failure = { _, _, m ->
                    _ui.update { it.copy(busy = false) }
                    onFail(m)
                    if (!quiet) fail(m)
                }
            )
        }
    }

    private fun setRequest(data: JsonElement?) {
        parse(data, CraneRequestView::class.java)?.let { r -> _ui.update { it.copy(request = r) } }
    }

    // ======================================================================== customer

    fun estimate(body: JSONObject?) {
        if (body == null) return
        _ui.update { it.copy(estimating = true, estimateFailed = false, sentToTeam = false) }
        post("customer/crane-requests/estimate", body, busy = false, onFail = {
            _ui.update { it.copy(estimating = false, estimateFailed = true) }
        }) { d ->
            _ui.update { it.copy(estimating = false, estimate = parse(d, RequestEstimate::class.java)) }
        }
    }

    fun create(body: JSONObject?, offer: Double, autoRaise: Boolean, autoMax: Double?, onSent: () -> Unit) {
        if (body == null) return
        val b = JSONObject(body.toString()).put("offer_amount", offer).put("auto_raise", autoRaise)
        if (autoRaise && autoMax != null) b.put("auto_raise_max", autoMax)
        post("customer/crane-requests/create", b, success = true) { d ->
            setRequest(d)
            onSent()
        }
    }

    /** The request in progress (searching or waiting for the advance), to reopen it */
    fun loadActive(onFound: () -> Unit = {}) {
        post("customer/crane-requests/active", JSONObject(), busy = false, quiet = true, onFail = { _ui.update { it.copy(activeChecked = true) } }) { d ->
            val r = parse(d, CraneRequestView::class.java)
            _ui.update { it.copy(request = r, activeChecked = true) }
            if (r != null) onFound()
        }
    }

    /** Last time the server was asked to check Razorpay for this screen (at most every 15 s) */
    private var lastPaySync = 0L

    fun refresh() {
        val req = _ui.value.request ?: return loadActive()
        val id = req.request_id ?: return loadActive()
        val pending = req.booking
        val payBookingId = pending?.booking_id
        val syncDue = System.currentTimeMillis() - lastPaySync > 15_000L
        if (syncDue && pending != null && payBookingId != null && pending.status == 8 && pending.advance_paid_at == null) {
            lastPaySync = System.currentTimeMillis()
            // a payment the app never heard back about (UPI app switch): the server asks Razorpay
            post("customer/payments/sync", JSONObject().put("booking_id", payBookingId), busy = false, quiet = true) { d ->
                val r = parse(d, PayResult::class.java)
                if (r?.paid == true) applyPaid(payBookingId, r)
                else post("customer/crane-requests/get", JSONObject().put("request_id", id), busy = false, quiet = true) { setRequest(it) }
            }
        } else {
            post("customer/crane-requests/get", JSONObject().put("request_id", id), busy = false, quiet = true) { setRequest(it) }
        }
    }

    /** A verified payment: advance -> the request shows the confirmed booking; final -> the paid screen */
    private fun applyPaid(bookingId: String, result: PayResult?) {
        if (result?.kind != "tip") _ui.update { it.copy(paidNow = true) }
        if (result?.kind == "final") {
            _ui.update { it.copy(finalPaidBookingId = bookingId, payingBookingId = null) }
        } else if (result?.kind == "tip") {
            _ui.update { it.copy(tipPaidBookingId = bookingId, payingBookingId = null) }
        } else {
            result?.request?.let { r -> _ui.update { it.copy(request = r, payingBookingId = null) } }
        }
    }

    private fun act(path: String, extra: JSONObject.() -> Unit = {}) {
        val id = _ui.value.request?.request_id ?: return
        val body = JSONObject().put("request_id", id).apply(extra)
        post(path, body, success = true) { setRequest(it) }
    }

    fun raise() = act("customer/crane-requests/raise")

    fun setAutoRaise(on: Boolean, max: Double?) = act("customer/crane-requests/auto-raise") {
        put("auto_raise", on)
        if (on && max != null) put("auto_raise_max", max)
    }

    /** Cancel the request; [onDone] runs once the server has cancelled it (back to step 4) */
    fun cancel(reason: String?, onDone: () -> Unit = {}) {
        val id = _ui.value.request?.request_id ?: return
        val body = JSONObject().put("request_id", id).apply { if (!reason.isNullOrBlank()) put("reason", reason) }
        post("customer/crane-requests/cancel", body, success = true) { d ->
            setRequest(d)
            onDone()
        }
    }

    /** "Need more time?": 5 more minutes to pay the advance, once */
    fun extendPayment() = act("customer/crane-requests/extend-payment")

    /** Advance: online through Razorpay; the test payment only while the server has no gateway */
    fun payAdvance() {
        val b = _ui.value.request?.booking ?: return
        val bookingId = b.booking_id ?: return
        if (b.online_payment == true) {
            startOnlinePayment(bookingId, "advance")
        } else {
            post("customer/crane-requests/pay-advance", JSONObject().put("booking_id", bookingId), success = true) { setRequest(it) }
        }
    }

    /** 1. ask the server for a Razorpay order; the activity then opens Checkout with it */
    fun startOnlinePayment(bookingId: String, kind: String, tipAmount: Double? = null) {
        val body = JSONObject().put("booking_id", bookingId).put("kind", kind)
        if (tipAmount != null) body.put("tip_amount", tipAmount)
        post("customer/payments/order", body) { d ->
            parse(d, PayOrder::class.java)?.let { order -> _ui.update { it.copy(pendingOrder = order, payingBookingId = bookingId) } }
        }
    }

    /** Checkout is open: forget the order so it is not opened twice */
    fun consumeOrder(): PayOrder? {
        val order = _ui.value.pendingOrder
        _ui.update { it.copy(pendingOrder = null) }
        return order
    }

    /** 2. Razorpay says paid: the server checks the signature before anything changes */
    fun onPaymentSuccess(orderId: String?, paymentId: String?, signature: String?) {
        val bookingId = _ui.value.payingBookingId ?: return
        val body = JSONObject()
            .put("booking_id", bookingId)
            .put("razorpay_order_id", orderId.orEmpty())
            .put("razorpay_payment_id", paymentId.orEmpty())
            .put("razorpay_signature", signature.orEmpty())
        _ui.update { it.copy(confirming = "paid") }
        post("customer/payments/verify", body, success = true, onFail = { _ui.update { it.copy(confirming = null) } }) { d ->
            _ui.update { it.copy(confirming = null) }
            applyPaid(bookingId, parse(d, PayResult::class.java))
        }
    }

    /** Cancelled or failed in Checkout: logged on the server, nothing changes for the booking */
    fun onPaymentError(orderId: String?, message: String?) {
        val bookingId = _ui.value.payingBookingId ?: return
        // Checkout can report an error although the money went through (UPI): the server asks Razorpay first
        _ui.update { it.copy(confirming = "checking") }
        post(
            "customer/payments/failed",
            JSONObject().put("booking_id", bookingId).put("razorpay_order_id", orderId.orEmpty()).put("reason", message.orEmpty().take(300)),
            busy = true, quiet = true,
            onFail = { _ui.update { it.copy(confirming = null) }; fail(string(R.string.rq_payment_not_done)) }
        ) { d ->
            _ui.update { it.copy(confirming = null) }
            val r = parse(d, PayResult::class.java)
            if (r?.paid == true) applyPaid(bookingId, r) else fail(string(R.string.rq_payment_not_done))
        }
    }

    fun consumeTipPaid(): String? {
        val id = _ui.value.tipPaidBookingId
        _ui.update { it.copy(tipPaidBookingId = null) }
        return id
    }

    fun consumeFinalPaid(): String? {
        val id = _ui.value.finalPaidBookingId
        _ui.update { it.copy(finalPaidBookingId = null) }
        return id
    }

    /** "No crane found": from an expired request, or straight from the review screen (with the 5 steps) */
    fun sendToTeam(note: String, requirements: JSONObject?) {
        val req = _ui.value.request
        val body = if (req?.can_send_to_team == true) {
            JSONObject().put("request_id", req.request_id)
        } else {
            requirements?.let { JSONObject(it.toString()) } ?: return
        }
        if (note.isNotBlank()) body.put("note", note.trim())
        post("customer/crane-requests/send-to-team", body, success = true) { d ->
            setRequest(d)
            _ui.update { it.copy(sentToTeam = true) }
        }
    }

    fun clearRequest() = _ui.update { it.copy(request = null, sentToTeam = false) }

    // ======================================================================== owner

    fun loadOwnerRequests(quiet: Boolean = false) {
        post("owner/crane-requests", JSONObject(), busy = false, quiet = quiet) { d ->
            _ui.update { it.copy(ownerList = parse(d, OwnerRequestList::class.java), ownerLoaded = true) }
        }
    }

    fun accept(requestId: String, craneId: String) {
        post(
            "owner/crane-requests/accept",
            JSONObject().put("request_id", requestId).put("crane_id", craneId),
            success = true,
            onFail = { loadOwnerRequests(quiet = true) }
        ) { d ->
            _ui.update { it.copy(acceptedBookingId = parse(d, AcceptedBooking::class.java)?.booking_id) }
            loadOwnerRequests(quiet = true)
        }
    }

    fun consumeAccepted(): String? {
        val id = _ui.value.acceptedBookingId
        _ui.update { it.copy(acceptedBookingId = null) }
        return id
    }
}
