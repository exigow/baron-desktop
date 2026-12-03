package baron

import android.app.Application
import baron.util.PathManager

class BaronApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        PathManager.home = filesDir.toPath()
    }
}
