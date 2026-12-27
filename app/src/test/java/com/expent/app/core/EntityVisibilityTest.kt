package com.expent.app.core

import com.expent.app.data.local.entity.CategoryEntity
import com.expent.app.data.local.entity.RecurringTemplateEntity
import com.expent.app.data.local.entity.TransactionEntity
import com.expent.app.data.local.entity.TransactionType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the per-account visibility rule for categories (and their budgets),
 *  recurring templates, and transactions on a shared device. */
class EntityVisibilityTest {

    private fun category(ownerId: String? = null) = CategoryEntity(
        name = "C",
        type = TransactionType.EXPENSE,
        iconName = null,
        colorArgb = 0,
        ownerId = ownerId
    )

    private fun template(ownerId: String? = null) = RecurringTemplateEntity(
        title = "T",
        amountCents = 100,
        type = TransactionType.EXPENSE,
        categoryId = null,
        note = null,
        frequency = RecurringFrequency.MONTHLY,
        dayOfMonth = 1,
        dayOfWeek = 1,
        nextDueEpochDay = 1,
        ownerId = ownerId
    )

    private fun transaction(ownerId: String? = null) = TransactionEntity(
        amountCents = 100,
        type = TransactionType.EXPENSE,
        categoryId = null,
        note = null,
        timestamp = 1,
        ownerId = ownerId
    )

    @Test
    fun `a category is visible only to its owner`() {
        val c = category(ownerId = "alice")
        assertTrue(c.visibleTo("alice"))
        assertFalse(c.visibleTo("bob"))
    }

    @Test
    fun `a template is visible only to its owner`() {
        val t = template(ownerId = "alice")
        assertTrue(t.visibleTo("alice"))
        assertFalse(t.visibleTo("bob"))
    }

    @Test
    fun `a transaction is visible only to its owner`() {
        val t = transaction(ownerId = "alice")
        assertTrue(t.visibleTo("alice"))
        assertFalse(t.visibleTo("bob"))
    }

    @Test
    fun `pre-ownership rows stay visible to any signed-in user`() {
        assertTrue(category().visibleTo("alice"))
        assertTrue(category().visibleTo("bob"))
        assertTrue(template().visibleTo("alice"))
        assertTrue(template().visibleTo("bob"))
        assertTrue(transaction().visibleTo("alice"))
        assertTrue(transaction().visibleTo("bob"))
    }

    @Test
    fun `a signed-out device shows everything`() {
        // Transactions have no sign-in gate, so signing out must not blank the
        // app: a signed-out device is a single-user phone.
        assertTrue(category(ownerId = "alice").visibleTo(null))
        assertTrue(template(ownerId = "alice").visibleTo(null))
        assertTrue(transaction(ownerId = "alice").visibleTo(null))
        assertTrue(transaction().visibleTo(null))
    }
}
