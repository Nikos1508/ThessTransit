package com.example.thesstransit.ui.data

import android.content.Context
import io.gitlab.mitsiosm.oseth.Oseth
import io.gitlab.mitsiosm.oseth.data.Route
import io.gitlab.mitsiosm.oseth.data.StopId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

/**
 * "Ευρετήριο" στάσης -> γραμμών.
 *
 * Το Oseth μας λέει για κάθε γραμμή ποιες στάσεις έχει (route -> stops).
 * Εδώ το αντιστρέφουμε: για κάθε στάση κρατάμε ποιες γραμμές περνούν από αυτή
 * (stop -> routes), ώστε η αναζήτηση να είναι μία απλή ανάγνωση και όχι
 * έλεγχος όλων των γραμμών.
 *
 * Χτίζεται μία φορά και μένει στη μνήμη. Αν αλλάξουν τα δεδομένα (sync),
 * καλούμε invalidate() και θα ξαναχτιστεί την επόμενη φορά που θα χρειαστεί.
 */
class StopRouteIndex private constructor(context: Context) {

    private val oseth = Oseth(context)

    // Κλειδώνει ώστε αν δύο οθόνες το ζητήσουν ταυτόχρονα, να χτιστεί μόνο μία φορά
    private val mutex = Mutex()

    // Το ευρετήριο. null = δεν έχει χτιστεί ακόμα (ή έχει ακυρωθεί)
    @Volatile
    private var index: Map<StopId, List<Route>>? = null

    /** Επιστρέφει όλες τις γραμμές που περνούν από τη στάση. */
    suspend fun routesAt(stopId: StopId): List<Route> {
        val current = index ?: build()
        return current[stopId].orEmpty()
    }

    /** Πετάει το ευρετήριο· θα ξαναχτιστεί με τα νέα δεδομένα στην επόμενη αναζήτηση. */
    fun invalidate() {
        index = null
    }

    private suspend fun build(): Map<StopId, List<Route>> = mutex.withLock {
        // Ίσως το έχτισε κάποιος άλλος όσο περιμέναμε το κλείδωμα
        index?.let { return it }

        // Το πολύ 8 γραμμές διαβάζονται ταυτόχρονα
        val limit = Semaphore(8)

        // Αν κάποια γραμμή αποτύχει να φορτώσει, το ευρετήριο θα είναι ελλιπές.
        // Τότε το χρησιμοποιούμε για αυτή τη φορά αλλά ΔΕΝ το αποθηκεύουμε,
        // ώστε την επόμενη φορά να ξαναδοκιμάσει και να μη χάνει γραμμές για πάντα.
        var complete = true

        // Βήμα 1: για κάθε γραμμή, διαβάζουμε τις στάσεις της (παράλληλα)
        val routeStops = coroutineScope {
            val routes = try {
                oseth.getRoutes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                complete = false
                emptyList()
            }
            routes.map { route ->
                async(Dispatchers.IO) {
                    limit.withPermit {
                        route to try {
                            oseth.getStopsFromRoute(route.id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            complete = false
                            emptyList()
                        }
                    }
                }
            }.awaitAll()
        }

        // Βήμα 2: αντιστροφή. Για κάθε στάση, προσθέτουμε τη γραμμή στη λίστα της
        val map = HashMap<StopId, MutableList<Route>>()
        for ((route, stops) in routeStops) {
            // toSet(): μια κυκλική γραμμή μπορεί να περνά 2 φορές από την ίδια στάση

            for (stopId in stops.map { it.id }.toSet()) {
                map.getOrPut(stopId) { mutableListOf() }.add(route)
            }
        }

        if(complete) index = map
        map
    }

    companion object {
        @Volatile
        private var instance: StopRouteIndex? = null

        /** Μία κοινή εκδοχή για όλη την εφαρμογή. */
        fun get(context: Context): StopRouteIndex =
            instance ?: synchronized(this) {
                instance ?: StopRouteIndex(context.applicationContext).also {
                    instance = it
                }
            }
    }
}