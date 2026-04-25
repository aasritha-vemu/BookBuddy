package com.example.bookbuddy.ui.ai

import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.bookbuddy.R
import com.example.bookbuddy.ui.data.model.ChatMessage // CORRECT PACKAGE

class ChatAdapter(private val messages: MutableList<ChatMessage>) :
    RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

    class ChatViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvMessage: TextView = view.findViewById(R.id.tvChatMessage)
        val layout: LinearLayout = view.findViewById(R.id.chatBubbleLayout)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chat_message, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val msg = messages[position]
        holder.tvMessage.text = msg.message

        val params = holder.tvMessage.layoutParams as LinearLayout.LayoutParams

        if (msg.isUser) {
            holder.layout.gravity = Gravity.END
            holder.tvMessage.setBackgroundResource(R.drawable.bg_bubble_user)
            holder.tvMessage.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.white))
            params.marginStart = 100
            params.marginEnd = 0
        } else {
            holder.layout.gravity = Gravity.START
            holder.tvMessage.setBackgroundResource(R.drawable.bg_bubble_ai)
            holder.tvMessage.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.text_primary))
            params.marginStart = 0
            params.marginEnd = 100
        }
        holder.tvMessage.layoutParams = params
    }

    override fun getItemCount() = messages.size

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }
}