package app.netshareplus

import app.netshareplus.util.AppLog
import android.app.Application
import android.util.Log
import app.netshareplus.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class NetShareApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(filesDir) { Log.i("NetShare", it) }
        startKoin {
            androidContext(this@NetShareApp)
            modules(appModules)
        }
    }
}
