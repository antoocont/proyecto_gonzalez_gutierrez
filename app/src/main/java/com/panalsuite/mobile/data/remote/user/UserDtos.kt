package com.panalsuite.mobile.data.remote.user

import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.domain.model.Role

data class LoginBody(
    val email: String,
    val password: String
)


data class UserDto(
    val id: Long,
    val fullName: String,
    val email: String,
    val role: Role,
    val team: String
)


fun UserDto.toEntity() = UserEntity(
    id = id,
    fullName = fullName,
    email = email,
    passwordHash = "",
    role = role,
    team = team
)