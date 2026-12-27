package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val RTDB_TAG = "RealtimePresence"

/**
 * Tracks real-time online executive presence in Firebase Realtime Database (`presence/{uid}`).
 * Uses `firebase_database_url` generated from `app/google-services.json`.
 */
class RealtimePresenceRepository(context: Context) {

    private val database: FirebaseDatabase? = try {
        val url = context.applicationContext.getString(R.string.firebase_database_url)
        if (url.startsWith("https://")) FirebaseDatabase.getInstance(url) else null
    } catch (e: Exception) {
        Log.w(RTDB_TAG, "Realtime Database URL unavailable: ${e.message}")
        null
    }

    private var connectionRef: DatabaseReference? = null
    private var connectionListener: ValueEventListener? = null
    private var currentPresenceRef: DatabaseReference? = null

    fun startPresence(uid: String, displayName: String) {
        val db = database ?: return
        if (uid.isBlank()) return
        stopPresence()

        val presenceRef = db.getReference("presence").child(uid)
        val connectedRef = db.getReference(".info/connected")
        currentPresenceRef = presenceRef
        connectionRef = connectedRef

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val connected = snapshot.getValue(Boolean::class.java) == true
                if (!connected) return
                presenceRef.onDisconnect().removeValue()
                val payload = mapOf(
                    "online" to true,
                    "lastSeen" to ServerValue.TIMESTAMP,
                    "displayName" to displayName.trim().take(120).ifBlank { "Executive" }
                )
                presenceRef.setValue(payload)
                    .addOnFailureListener { e ->
                        Log.w(RTDB_TAG, "Failed to publish RTDB presence: ${e.message}")
                    }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(RTDB_TAG, "RTDB connection listener cancelled: ${error.message}")
            }
        }
        connectionListener = listener
        connectedRef.addValueEventListener(listener)
    }

    fun stopPresence() {
        connectionListener?.let { listener ->
            connectionRef?.removeEventListener(listener)
        }
        currentPresenceRef?.removeValue()
        connectionListener = null
        connectionRef = null
        currentPresenceRef = null
    }

    fun observeOnlineCount(): Flow<Int> = callbackFlow {
        val db = database
        if (db == null) {
            trySend(0)
            close()
            return@callbackFlow
        }
        val ref = db.getReference("presence")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val count = snapshot.children.count { child ->
                    child.child("online").getValue(Boolean::class.java) == true
                }
                trySend(count)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(RTDB_TAG, "RTDB presence count unavailable: ${error.message}")
                trySend(0)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}
