package org.irena.xposedmodule.bridge;

import android.content.pm.ApplicationInfo;

import io.github.libxposed.api.XposedModuleInterface;

public class LoadPackageParam {
    public final String packageName;
    public final ClassLoader classLoader;
    public final ApplicationInfo appInfo;
    public final boolean isFirstPackage;
    public LoadPackageParam(XposedModuleInterface.PackageLoadedParam p) {
        packageName = p.getPackageName();
        classLoader = p.getClassLoader();
        appInfo = p.getApplicationInfo();
        isFirstPackage = p.isFirstPackage();
    }
}
