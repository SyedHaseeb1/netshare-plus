package app.netshareplus.di

import android.content.Context
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

class AppModulesTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun everyDependencyCanBeResolved() {
        module { includes(appModules) }.verify(extraTypes = listOf(Context::class))
    }
}
