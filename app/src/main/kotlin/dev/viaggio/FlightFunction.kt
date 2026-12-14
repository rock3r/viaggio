package dev.viaggio

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
  serviceName = "FlightFunctionService",
  appFunctionXmlFileName = "flight_functions",
)
abstract class FlightFunction : AppFunctionService() {
  /**
   * Reads the fictional ANA NH 208 flight status from Milan to Tokyo on 14 May 2027, not live data.
   *
   * @return The demo flight's status, gate change, boarding and departure times in Milan local time.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  fun getFlightStatus(): String =
    "Demo: ANA NH 208 (MXP to HND), 14 May 2027. On time. Gate changed from B12 to B24. " +
      "Boarding at 13:35, departure at 14:15 (Milan time, Terminal 1)."
}
