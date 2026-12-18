plugins{id("com.android.application")}
android{namespace="com.gyan.soraai";compileSdk=34
 defaultConfig{applicationId="com.gyan.soraai";minSdk=26;targetSdk=34;versionCode=2;versionName="2.0.0"}
 signingConfigs{create("release"){val ks=System.getenv("SORAAI_KEYSTORE_FILE");if(!ks.isNullOrBlank()){storeFile=file(ks);storePassword=System.getenv("SORAAI_KEYSTORE_PASSWORD");keyAlias=System.getenv("SORAAI_KEY_ALIAS");keyPassword=System.getenv("SORAAI_KEY_PASSWORD")}}}
 buildTypes{release{isMinifyEnabled=true;isShrinkResources=true;proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro");signingConfig=if(System.getenv("SORAAI_KEYSTORE_FILE").isNullOrBlank())signingConfigs.getByName("debug")else signingConfigs.getByName("release")}}
 compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17}}
dependencies{}
