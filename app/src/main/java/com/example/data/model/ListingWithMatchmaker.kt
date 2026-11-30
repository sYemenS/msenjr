package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class ListingWithMatchmaker(
    @Embedded val listing: MarriageListingEntity,
    @Relation(
        parentColumn = "matchmakerId",
        entityColumn = "id"
    )
    val matchmaker: MatchmakerEntity?
)
