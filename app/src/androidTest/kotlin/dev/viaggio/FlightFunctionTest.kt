package dev.viaggio

import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionRequest
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.content.Context
import android.os.CancellationSignal
import androidx.core.os.asOutcomeReceiver
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class FlightFunctionTest {
  @Test
  @SdkSuppress(minSdkVersion = 36)
  fun returnsOnlyDemoStatus() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = checkNotNull(context.getSystemService(AppFunctionManager::class.java))
    val request = ExecuteAppFunctionRequest.Builder(
      context.packageName,
      FlightFunctionService.FUNCTION_ID_GET_FLIGHT_STATUS,
    ).build()
    val response = withTimeout(10_000) {
      suspendCancellableCoroutine<ExecuteAppFunctionResponse> {
        manager.executeAppFunction(request, context.mainExecutor, CancellationSignal(), it.asOutcomeReceiver())
      }
    }
    assertEquals(
      "Demo: ANA NH 208 (MXP to HND), 14 May 2027. On time. Gate changed from B12 to B24. " +
        "Boarding at 13:35, departure at 14:15 (Milan time, Terminal 1).",
      response.resultDocument.getPropertyString(ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE),
    )
  }
}
