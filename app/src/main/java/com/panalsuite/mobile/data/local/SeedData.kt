package com.panalsuite.mobile.data.local

import com.panalsuite.mobile.data.local.entity.UserEntity
import com.panalsuite.mobile.domain.model.Role
import com.panalsuite.mobile.util.PasswordHasher
object SeedData {
    private const val DEMO_PASSWORD = "Demo1234"
    private const val TEAM_SUPPORT = "Soporte TI"
    private const val TEAM_INFRASTRUCTURE = "Infraestructura"

    fun users(): List<UserEntity> {
        val passwordHash = PasswordHasher.hash(DEMO_PASSWORD)
        return listOf(
            UserEntity(
                id = 1,
                fullName = "Camila Rojas",
                email = "camila.rojas@panalsuite.test",
                passwordHash = passwordHash,
                role = Role.REQUESTER,
                team = "Tiendas",
            ),
            UserEntity(
                id = 2,
                fullName = "Javiera Mora",
                email = "javiera.mora@panalsuite.test",
                passwordHash = passwordHash,
                role = Role.REQUESTER,
                team = "Farmacia"
            ),
            UserEntity(
                id = 3,
                fullName = "Diego Fuentes",
                email = "diego.fuentes@panalsuite.test",
                passwordHash = passwordHash,
                role = Role.RESOLVER,
                team = TEAM_SUPPORT
            ),
            UserEntity(
                id = 4,
                fullName = "Valentina Soto",
                email = "valentina.soto@panalsuite.test",
                passwordHash = passwordHash,
                role = Role.RESOLVER,
                team = TEAM_INFRASTRUCTURE
            ),
            UserEntity(
                id = 5,
                fullName = "Matías Pizarro",
                email = "matias.pizarro@panalsuite.test",
                passwordHash = passwordHash,
                role = Role.SUPERVISOR,
                team = "Operaciones"
            )
        )
    }
}