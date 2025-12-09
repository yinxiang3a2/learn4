package com.example.finalwork.mvp

import com.example.finalwork.R

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class CommentDialogFragment : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_comment, container, false)
    }

    companion object {
        fun newInstance(videoId: String): CommentDialogFragment {
            val fragment = CommentDialogFragment()
            val args = Bundle()
            args.putString("videoId", videoId)
            fragment.arguments = args
            return fragment
        }
    }
}
