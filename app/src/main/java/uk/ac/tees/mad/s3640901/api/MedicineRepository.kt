package uk.ac.tees.mad.s3640901.api

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class MedicineRepository(
    private val service: OpenFdaService = OpenFdaService.create()
) {

    suspend fun suggestMedicine(
        prefix: String
    ): Result<List<MedicineSuggestion>> = withContext(Dispatchers.IO) {

        val cleanPrefix = prefix.trim()

        if (cleanPrefix.length < 2) {
            return@withContext Result.success(emptyList())
        }

        val query =
            "(openfda.generic_name:$cleanPrefix* " +
                    "OR openfda.brand_name:$cleanPrefix*)"

        try {
            val response = service.searchDrugLabels(
                search = query,
                limit = 50
            )

            val suggestions = response.results
                .flatMap { label ->
                    label.openFda?.genericName.orEmpty() +
                            label.openFda?.brandName.orEmpty()
                }
                .map { it.trim() }
                .filter {
                    it.isNotBlank() &&
                            it.startsWith(
                                cleanPrefix,
                                ignoreCase = true
                            )
                }
                .distinctBy {
                    it.lowercase()
                }
                .sorted()
                .take(20)
                .map {
                    MedicineSuggestion(it)
                }

            Result.success(suggestions)

        } catch (exception: HttpException) {
            Log.e(
                "OpenFDA",
                "HTTP error: ${exception.code()}",
                exception
            )

            if (exception.code() == 404) {
                Result.success(emptyList())
            } else {
                Result.failure(exception)
            }

        } catch (exception: IOException) {
            Log.e(
                "OpenFDA",
                "No internet connection",
                exception
            )

            Result.failure(exception)

        } catch (exception: Exception) {
            Log.e(
                "OpenFDA",
                "Unexpected OpenFDA error",
                exception
            )

            Result.failure(exception)
        }
    }
}