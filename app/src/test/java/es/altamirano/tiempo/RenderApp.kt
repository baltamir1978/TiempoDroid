package es.altamirano.tiempo

/** La app de verdad para las pruebas que pintan pantallas: Robolectric no arranca WorkManager solo. */
class RenderApp : TiempoApp(), androidx.work.Configuration.Provider {
    override val workManagerConfiguration: androidx.work.Configuration get() = androidx.work.Configuration.Builder().build()
}
