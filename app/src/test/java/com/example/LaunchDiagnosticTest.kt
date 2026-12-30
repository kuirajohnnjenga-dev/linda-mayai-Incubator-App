package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HatchPulseDatabase
import com.example.data.remote.DjangoApiClient
import com.example.data.remote.DjangoApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LaunchDiagnosticTest {

    @Test
    fun diagnoseRetrofitAndMoshi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val client = DjangoApiClient(context)
        val baseUrl = client.getBaseUrl()
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .validateEagerly(true)
            .build()
        val service = retrofit.create(DjangoApiService::class.java)
        requireNotNull(service)
    }

    @Test
    fun diagnoseRoomDatabase() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = HatchPulseDatabase.getInstance(context)
        db.catalogItemDao().deleteAll()
        db.marketListingDao().deleteAllSynced()
        db.close()
    }

    @Test
    fun diagnoseMainActivityLaunch() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        controller.setup()
        controller.pause().stop().destroy()
    }
}
