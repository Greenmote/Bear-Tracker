package com.example.domain

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BristolType1Color
import com.example.ui.theme.BristolType2Color
import com.example.ui.theme.BristolType3Color
import com.example.ui.theme.BristolType4Color
import com.example.ui.theme.BristolType5Color
import com.example.ui.theme.BristolType6Color
import com.example.ui.theme.BristolType7Color

data class BristolTypeInfo(
    val type: Int,
    val shortLabel: String,
    val description: String,
    val accentColor: Color
)

object BristolChart {
    val types: List<BristolTypeInfo> = listOf(
        BristolTypeInfo(
            type = 1,
            shortLabel = "Acorn Trail",
            description = "Separate hard lumps, like nuts (hard to pass)",
            accentColor = BristolType1Color
        ),
        BristolTypeInfo(
            type = 2,
            shortLabel = "Pinecone Log",
            description = "Sausage-shaped but lumpy",
            accentColor = BristolType2Color
        ),
        BristolTypeInfo(
            type = 3,
            shortLabel = "Bark Log",
            description = "Like a sausage with cracks on the surface",
            accentColor = BristolType3Color
        ),
        BristolTypeInfo(
            type = 4,
            shortLabel = "Smooth Cedar",
            description = "Like a smooth, soft sausage or snake",
            accentColor = BristolType4Color
        ),
        BristolTypeInfo(
            type = 5,
            shortLabel = "Mossy Blobs",
            description = "Soft blobs with clear-cut edges",
            accentColor = BristolType5Color
        ),
        BristolTypeInfo(
            type = 6,
            shortLabel = "Forest Mush",
            description = "Fluffy pieces with ragged edges, mushy",
            accentColor = BristolType6Color
        ),
        BristolTypeInfo(
            type = 7,
            shortLabel = "Woodland Brook",
            description = "Watery, no solid pieces, entirely liquid",
            accentColor = BristolType7Color
        )
    )

    fun infoFor(type: Int): BristolTypeInfo {
        val clamped = type.coerceIn(1, 7)
        return types[clamped - 1]
    }
}
