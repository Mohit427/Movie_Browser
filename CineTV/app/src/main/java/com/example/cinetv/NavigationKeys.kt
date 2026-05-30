package com.example.cinetv

import kotlinx.serialization.Serializable

@Serializable
object HomeDestination

@Serializable
object SearchDestination

@Serializable
data class DetailDestination(val movieId: Int)
