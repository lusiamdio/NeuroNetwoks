package com.example

import android.content.Context
import android.net.Uri
import androidx.fragment.app.FragmentActivity
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.DeepLinkParser
import com.example.core.DeepLinkTarget
import com.example.core.LocaleManager
import com.example.core.findFragmentActivity
import com.example.data.local.ContactEntity
import com.example.data.local.NeuroDatabase
import com.example.data.local.ProfileEntity
import com.example.data.model.Contact
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Neuro NetWorks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Neuro NetWorks", context.getString(R.string.app_name))
    }

    @Test
    fun `deep link parser validates host scheme and uuid`() {
        val uuid = "550e8400-e29b-41d4-a716-446655440000"
        val cardTarget = DeepLinkParser.parse(Uri.parse("https://neuronetworks.app/card/$uuid"))
        assertEquals(DeepLinkTarget.Card(uuid), cardTarget)

        val inviteTarget = DeepLinkParser.parse(Uri.parse("https://www.neuronetworks.app/invite/$uuid"))
        assertEquals(DeepLinkTarget.Invite(uuid), inviteTarget)

        assertNull(DeepLinkParser.parse(Uri.parse("http://neuronetworks.app/card/$uuid")))
        assertNull(DeepLinkParser.parse(Uri.parse("https://phishing.example.com/card/$uuid")))
        assertNull(DeepLinkParser.parse(Uri.parse("https://neuronetworks.app/card/not-a-uuid")))

        assertEquals(DeepLinkTarget.Route("alerts"), DeepLinkParser.parseRouteExtra("alerts"))
        assertNull(DeepLinkParser.parseRouteExtra("malicious_route"))
    }

    @Test
    fun `room database caches and clears user records`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NeuroDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val profile = UserProfile(id = "u1", userId = "u1", uuid = "550e8400-e29b-41d4-a716-446655440000", fullName = "Ada Lovelace", email = "ada@example.com")
            val contact = Contact(id = "c1", userId = "u1", uuid = "11111111-2222-4333-8444-555555555555", fullName = "Grace Hopper")

            db.profileDao().upsert(ProfileEntity.fromModel(profile))
            db.contactDao().upsert(ContactEntity.fromModel(contact))

            assertEquals("Ada Lovelace", db.profileDao().observeProfile("u1").first()?.fullName)
            assertEquals(1, db.contactDao().observeContacts("u1").first().size)

            db.contactDao().clearForUser("u1")
            db.profileDao().deleteByUser("u1")

            assertNull(db.profileDao().observeProfile("u1").first())
            assertTrue(db.contactDao().observeContacts("u1").first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `locale wrapper switches EN PT FR strings while preserving FragmentActivity`() {
        val controller = Robolectric.buildActivity(FragmentActivity::class.java).setup()
        val activity = controller.get()

        val enCtx = LocaleManager.wrapContextPreservingActivity(activity, AppLanguage.ENGLISH)
        val ptCtx = LocaleManager.wrapContextPreservingActivity(activity, AppLanguage.PORTUGUESE)
        val frCtx = LocaleManager.wrapContextPreservingActivity(activity, AppLanguage.FRENCH)

        assertEquals("Settings", enCtx.getString(R.string.nav_settings))
        assertEquals("Definições", ptCtx.getString(R.string.nav_settings))
        assertEquals("Paramètres", frCtx.getString(R.string.nav_settings))

        assertSame(activity, ptCtx.findFragmentActivity())
        assertSame(activity, frCtx.findFragmentActivity())
    }
}
