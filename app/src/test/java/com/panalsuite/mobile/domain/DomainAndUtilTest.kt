package com.panalsuite.mobile.domain

import com.panalsuite.mobile.R
import com.panalsuite.mobile.data.repository.NewTicket
import com.panalsuite.mobile.domain.model.Priority
import com.panalsuite.mobile.domain.model.TicketCategory
import com.panalsuite.mobile.domain.model.TicketStatus
import com.panalsuite.mobile.domain.model.TicketWorkflow
import com.panalsuite.mobile.util.PasswordHasher
import com.panalsuite.mobile.util.TimeFormat
import com.panalsuite.mobile.util.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test


class DomainAndUtilTest {

    @Test
    fun workflow_matchesBackendRules() {
        assertEquals(listOf(TicketStatus.IN_PROGRESS), TicketWorkflow.nextStatuses(TicketStatus.OPEN))
        assertEquals(listOf(TicketStatus.ON_HOLD, TicketStatus.RESOLVED), TicketWorkflow.nextStatuses(TicketStatus.IN_PROGRESS))
        assertEquals(listOf(TicketStatus.IN_PROGRESS), TicketWorkflow.nextStatuses(TicketStatus.ON_HOLD))
        assertEquals(listOf(TicketStatus.CLOSED, TicketStatus.IN_PROGRESS), TicketWorkflow.nextStatuses(TicketStatus.RESOLVED))
        assertTrue(TicketWorkflow.nextStatuses(TicketStatus.CLOSED).isEmpty())
    }

    @Test
    fun newTicket_teamDependsOnCategory() {
        fun team(category: TicketCategory) = NewTicket("t", "d", "b", category, Priority.LOW).team
        assertEquals("Infraestructura", team(TicketCategory.INFRASTRUCTURE))
        assertEquals("Infraestructura", team(TicketCategory.PHARMACY))
        assertEquals("Soporte TI", team(TicketCategory.STORE))
        assertEquals("Soporte TI", team(TicketCategory.SUPPLIER))
        assertEquals("Soporte TI", team(TicketCategory.INTERNAL_SUPPORT))
    }

    @Test
    fun validators_email() {
        assertEquals(R.string.error_email_required, Validators.validateEmail(" "))
        assertEquals(R.string.error_email_invalid, Validators.validateEmail("camila@"))
        assertNull(Validators.validateEmail("camila.rojas@panalsuite.test"))
    }

    @Test
    fun validators_password() {
        assertEquals(R.string.error_password_required, Validators.validatePassword(""))
        assertEquals(R.string.error_password_too_short, Validators.validatePassword("1234567"))
        assertNull(Validators.validatePassword("Demo1234"))
    }

    @Test
    fun validators_comment() {
        assertEquals(R.string.error_comment_required, Validators.validateComment("   "))
        assertEquals(R.string.error_comment_too_long, Validators.validateComment("a".repeat(301)))
        assertNull(Validators.validateComment("Listo"))
    }

    @Test
    fun validators_ticketTitle() {
        assertEquals(R.string.error_title_required, Validators.validateTicketTitle(""))
        assertEquals(R.string.error_title_too_short, Validators.validateTicketTitle("Caja"))
        assertEquals(R.string.error_title_too_long, Validators.validateTicketTitle("a".repeat(81)))
        assertNull(Validators.validateTicketTitle("Caja sin red"))
    }

    @Test
    fun validators_ticketDescription() {
        assertEquals(R.string.error_description_required, Validators.validateTicketDescription(" "))
        assertEquals(R.string.error_description_too_short, Validators.validateTicketDescription("Corta"))
        assertEquals(R.string.error_description_too_long, Validators.validateTicketDescription("a".repeat(501)))
        assertNull(Validators.validateTicketDescription("La caja 2 no conecta a la red"))
    }

    @Test
    fun validators_branchAndCategory() {
        assertEquals(R.string.error_branch_required, Validators.validateBranch(""))
        assertEquals(R.string.error_branch_too_short, Validators.validateBranch("AB"))
        assertNull(Validators.validateBranch("Tienda Maipú"))
        assertEquals(R.string.error_category_required, Validators.validateCategory(null))
        assertNull(Validators.validateCategory(TicketCategory.STORE))
    }

    @Test
    fun regex_rejectsSymbolOnlyAndUnsafeText() {
        assertEquals(R.string.error_title_invalid, Validators.validateTicketTitle(".-.-.-.-..-."))
        assertEquals(R.string.error_title_invalid, Validators.validateTicketTitle("12345 678"))
        assertEquals(R.string.error_title_invalid, Validators.validateTicketTitle("<script>"))
        assertEquals(R.string.error_description_invalid, Validators.validateTicketDescription(".-.-.-.-.-.-.-"))
        assertEquals(R.string.error_description_invalid, Validators.validateTicketDescription("Falla {grave} [caja]"))
        assertEquals(R.string.error_branch_invalid, Validators.validateBranch("---"))
        assertEquals(R.string.error_branch_invalid, Validators.validateBranch("Tienda <Centro>"))
        assertEquals(R.string.error_comment_invalid, Validators.validateComment("..."))
        assertEquals(R.string.error_comment_invalid, Validators.validateComment("a"))
    }

    @Test
    fun regex_acceptsRealisticText() {
        assertNull(Validators.validateTicketTitle("¿POS de la caja 3 no enciende?"))
        assertNull(Validators.validateTicketDescription("Desde las 9:00 no hay red Wi-Fi (sucursal #2).\nRevisar router."))
        assertNull(Validators.validateBranch("Farmacia Ñuñoa #2"))
        assertNull(Validators.validateBranch("Av. O'Higgins 1/2"))
        assertNull(Validators.validateComment("Ok, listo"))
    }

    @Test
    fun timeFormat_relative() {
        val now = 10L * 24 * 60 * 60 * 1000
        assertEquals("ahora", TimeFormat.relative(now - 30_000, now))
        assertEquals("ahora", TimeFormat.relative(now + 60_000, now))
        assertEquals("hace 5 min", TimeFormat.relative(now - 5 * 60_000, now))
        assertEquals("hace 3 h", TimeFormat.relative(now - 3 * 3_600_000, now))
        assertEquals("hace 2 d", TimeFormat.relative(now - 2 * 86_400_000, now))
    }

    @Test
    fun timeFormat_dateTime_usesDayMonthYear() {
        val formatted = TimeFormat.dateTime(0L)
        assertTrue(Regex("""\d{2}/\d{2}/\d{4} \d{2}:\d{2}""").matches(formatted))
    }

    @Test
    fun passwordHasher_isSha256Hex() {
        assertEquals(
            "b22f213ec710f0b0e86297d10279d69171f50f01a04edf40f472a563e7ad8576",
            PasswordHasher.hash("Demo1234")
        )
    }
}