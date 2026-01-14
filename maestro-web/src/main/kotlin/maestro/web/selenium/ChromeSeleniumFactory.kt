package maestro.web.selenium

import org.openqa.selenium.WebDriver
import org.openqa.selenium.chrome.ChromeDriver
import org.openqa.selenium.chrome.ChromeDriverService
import org.openqa.selenium.chrome.ChromeOptions
import org.openqa.selenium.chromium.ChromiumDriverLogLevel
import org.slf4j.LoggerFactory
import java.io.File
import java.util.logging.Level
import java.util.logging.Logger

class ChromeSeleniumFactory(
    private val isHeadless: Boolean
) : SeleniumFactory {

    override fun create(extension: String?): WebDriver {
        System.setProperty("webdriver.chrome.silentOutput", "true")
        System.setProperty(ChromeDriverService.CHROME_DRIVER_SILENT_OUTPUT_PROPERTY, "true")
        Logger.getLogger("org.openqa.selenium").level = Level.OFF
        Logger.getLogger("org.openqa.selenium.devtools.CdpVersionFinder").level = Level.OFF

        val driverService = ChromeDriverService.Builder()
            .withLogLevel(ChromiumDriverLogLevel.OFF)
            .build()

        return ChromeDriver(
            driverService,
            ChromeOptions().apply {
                addArguments("--remote-allow-origins=*")
                addArguments("--disable-search-engine-choice-screen")
                addArguments("--lang=en")

                // Disable password management
                addArguments("--password-store=basic")
                val chromePrefs = hashMapOf<String, Any>(
                    "credentials_enable_service" to false,
                    "profile.password_manager_enabled" to false,
                    "profile.password_manager_leak_detection" to false   // important one
                )
                setExperimentalOption("prefs", chromePrefs)

                // Load browser extension
                extension?.let { path ->
                    validateExtension(path)
                    addArguments("--load-extension=$path")

                    if (isHeadless) {
                        LOGGER.warn("Loading browser extension in headless mode - some extension features may not work correctly")
                    }
                }

                if (isHeadless) {
                    addArguments("--headless=new")
                    addArguments("--window-size=1024,768")
                    setExperimentalOption("detach", true)
                }
            }
        )
    }

    private fun validateExtension(path: String) {
        val extensionDir = File(path)
        require(extensionDir.exists()) {
            "Extension directory not found: $path"
        }
        require(extensionDir.isDirectory) {
            "Extension path must be a directory: $path"
        }
        val manifest = File(extensionDir, "manifest.json")
        require(manifest.exists()) {
            "Extension missing manifest.json: $path"
        }
    }

    companion object {
        private val LOGGER = LoggerFactory.getLogger(ChromeSeleniumFactory::class.java)
    }
}
