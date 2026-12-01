package com.gerardo.wurf

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.gerardo.wurf.playback.PlayerViewModel
import com.gerardo.wurf.ui.LibraryViewModel
import com.gerardo.wurf.ui.WurfRoot

class MainActivity : AppCompatActivity() {

    private val libraryViewModel: LibraryViewModel by viewModels()
    private val playerViewModel: PlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WurfRoot(
                libraryVm = libraryViewModel,
                playerVm = playerViewModel
            )
        }
    }
}
