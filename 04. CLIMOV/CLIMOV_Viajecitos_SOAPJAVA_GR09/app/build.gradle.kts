plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "ec.edu.monster"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "ec.edu.climov_viajecitos_soapjava_gr09"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        // Servidor SOAP de Aerolíneas Cóndor. 10.0.2.2 es la PC vista desde el emulador; en un celular
        // se cambia en la pantalla de inicio de sesión (Servidor) o con -PsoapUrl=https://drinking-devoutly-situation.ngrok-free.dev/WS_Condor_SOAPJAVA_GR09
        buildConfigField("String", "SOAP_URL", "\"${providers.gradleProperty("soapUrl").orElse("https://drinking-devoutly-situation.ngrok-free.dev/WS_Condor_SOAPJAVA_GR09").get()}\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // kSOAP2: arma y lee los sobres SOAP 1.1 de WSLogin, WSVuelos y WSCompras
    implementation(libs.ksoap2.android) {
        exclude(group = "com.squareup.okhttp3") // el envío HTTP lo hace HttpURLConnection (SoapCliente.kt)
    }
    // ZXing: genera el código QR del cobro y lo lee con la cámara (mashup de pagos QR)
    implementation(libs.zxing.android.embedded)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
