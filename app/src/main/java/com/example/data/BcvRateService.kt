package com.example.data

import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET

data class DolarApiResponse(
  @Json(name = "fuente") val fuente: String? = null,
  @Json(name = "nombre") val nombre: String? = null,
  @Json(name = "promedio") val promedio: Double? = null,
  @Json(name = "fechaActualizacion") val fechaActualizacion: String? = null,
)

interface BcvApiService {
  @GET("v1/dolares/oficial")
  suspend fun getOfficialBcvRate(): DolarApiResponse

  @GET("v1/dolares/oficial/ultimo")
  suspend fun getLatestOfficialBcvRate(): DolarApiResponse
}

data class BcvRateState(
  val rate: Double? = null,
  val updatedAtText: String = "",
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
)

class BcvRateRepository {
  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(10, TimeUnit.SECONDS)
    .build()

  private val api: BcvApiService = Retrofit.Builder()
    .baseUrl("https://ve.dolarapi.com/")
    .client(okHttpClient)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(BcvApiService::class.java)

  suspend fun fetchDailyBcvRate(): BcvRateState = withContext(Dispatchers.IO) {
    try {
      val primary = try {
        api.getOfficialBcvRate()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        api.getLatestOfficialBcvRate()
      }

      val rateValue = primary.promedio?.takeIf { it > 0.0 }
      if (rateValue != null) {
        BcvRateState(
          rate = rateValue,
          updatedAtText = formatBcvTimestamp(primary.fechaActualizacion),
          isLoading = false,
          errorMessage = null,
        )
      } else {
        BcvRateState(
          rate = null,
          updatedAtText = "",
          isLoading = false,
          errorMessage = "No se recibió un valor BCV válido.",
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Error fetching BCV rate", e)
      BcvRateState(
        rate = null,
        updatedAtText = "",
        isLoading = false,
        errorMessage = "No se pudo consultar la tasa BCV.",
      )
    }
  }

  private fun formatBcvTimestamp(rawIso: String?): String {
    if (rawIso.isNullOrBlank()) return "Hoy"
    val patterns = listOf(
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ss",
    )
    for (pattern in patterns) {
      try {
        val parser = SimpleDateFormat(pattern, Locale.US).apply {
          timeZone = TimeZone.getTimeZone("UTC")
        }
        val parsed = parser.parse(rawIso)
        if (parsed != null) {
          val out = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-VE"))
          return out.format(parsed)
        }
      } catch (_: Exception) {
      }
    }
    return rawIso.take(10)
  }

  private companion object {
    const val TAG = "BcvRateRepository"
  }
}
