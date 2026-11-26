package com.example.dacs3.network

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.dacs3.BuildConfig
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import ua.naiksoftware.stomp.Stomp
import ua.naiksoftware.stomp.StompClient
import ua.naiksoftware.stomp.dto.LifecycleEvent
import ua.naiksoftware.stomp.dto.StompHeader

enum class SocketState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

object SocketManager {
    private const val TAG = "SocketManager"
    private val WS_URL = BuildConfig.WS_URL

    private var stompClient: StompClient? = null
    private val compositeDisposable = CompositeDisposable()
    private val activeTopicDisposables = HashMap<String, Disposable>()

    private val _connectionState = MutableLiveData(SocketState.DISCONNECTED)
    val connectionState: LiveData<SocketState> = _connectionState

    private var currentToken: String? = null
    private var autoReconnect = true
    private val reconnectHandler = Handler(Looper.getMainLooper())
    private var reconnectAttempts = 0
    private const val MAX_RECONNECT_DELAY_MS = 10000L

    @Synchronized
    fun connect(token: String?) {
        currentToken = token
        autoReconnect = true

        if (stompClient != null && stompClient!!.isConnected) {
            Log.d(TAG, "Socket already connected.")
            _connectionState.postValue(SocketState.CONNECTED)
            return
        }

        _connectionState.postValue(SocketState.CONNECTING)
        Log.d(TAG, "Connecting to WebSocket: $WS_URL")

        try {
            // Clean up any stale client before creating a new connection
            try {
                stompClient?.disconnect()
            } catch (_: Exception) {}
            stompClient = Stomp.over(Stomp.ConnectionProvider.OKHTTP, WS_URL)

            val headers = ArrayList<StompHeader>()
            if (!token.isNullOrEmpty()) {
                headers.add(StompHeader("Authorization", "Bearer $token"))
            }

            val lifecycleDisposable = stompClient!!.lifecycle().subscribe({ event ->
                when (event.type) {
                    LifecycleEvent.Type.OPENED -> {
                        Log.d(TAG, "Stomp connection OPENED")
                        reconnectAttempts = 0
                        _connectionState.postValue(SocketState.CONNECTED)
                    }
                    LifecycleEvent.Type.CLOSED -> {
                        Log.d(TAG, "Stomp connection CLOSED")
                        _connectionState.postValue(SocketState.DISCONNECTED)
                        scheduleReconnect()
                    }
                    LifecycleEvent.Type.ERROR -> {
                        Log.e(TAG, "Stomp connection ERROR: ${event.exception?.message}")
                        _connectionState.postValue(SocketState.DISCONNECTED)
                        scheduleReconnect()
                    }
                    else -> {}
                }
            }, { error ->
                Log.e(TAG, "Stomp lifecycle error: ${error.message}")
                _connectionState.postValue(SocketState.DISCONNECTED)
                scheduleReconnect()
            })

            compositeDisposable.add(lifecycleDisposable)
            stompClient!!.connect(headers)

        } catch (e: Exception) {
            Log.e(TAG, "Exception during socket connect: ${e.message}")
            _connectionState.postValue(SocketState.DISCONNECTED)
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect() {
        if (!autoReconnect) return
        reconnectAttempts++
        val delay = (reconnectAttempts * 2000L).coerceAtMost(MAX_RECONNECT_DELAY_MS)
        Log.d(TAG, "Scheduling reconnect in ${delay}ms (attempt $reconnectAttempts)")
        reconnectHandler.removeCallbacksAndMessages(null)
        reconnectHandler.postDelayed({
            if (autoReconnect && _connectionState.value != SocketState.CONNECTED) {
                connect(currentToken)
            }
        }, delay)
    }

    @SuppressLint("CheckResult")
    @Synchronized
    fun subscribe(topic: String, onMessage: (String) -> Unit): Disposable? {
        if (stompClient == null) {
            Log.w(TAG, "Cannot subscribe to $topic: stompClient is null")
            return null
        }

        // Unsubscribe existing for same topic if any
        activeTopicDisposables[topic]?.dispose()

        val disposable = stompClient!!.topic(topic).subscribe({ topicMessage ->
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Message received on topic $topic")
            }
            onMessage(topicMessage.payload)
        }, { error ->
            Log.e(TAG, "Subscription error on $topic: ${error.message}")
        })

        activeTopicDisposables[topic] = disposable
        compositeDisposable.add(disposable)
        return disposable
    }

    @Synchronized
    fun unsubscribe(topic: String) {
        activeTopicDisposables.remove(topic)?.dispose()
    }

    @Synchronized
    fun disconnect() {
        Log.d(TAG, "Disconnecting WebSocket")
        autoReconnect = false
        reconnectHandler.removeCallbacksAndMessages(null)
        try {
            activeTopicDisposables.values.forEach { it.dispose() }
            activeTopicDisposables.clear()
            compositeDisposable.clear()
            stompClient?.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting: ${e.message}")
        } finally {
            stompClient = null
            _connectionState.postValue(SocketState.DISCONNECTED)
        }
    }
}
