package hu.blackbelt.judo.ui.generator.playwright;

import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;
import lombok.extern.java.Log;


import hu.blackbelt.judo.meta.ui.*;
import hu.blackbelt.judo.meta.ui.data.*;

import java.util.Collection;
import java.util.Comparator;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.ui.generator.react.UiTableHelper.*;
import static hu.blackbelt.judo.ui.generator.typescript.rest.commons.UiCommonsHelper.restParamName;

@Log
@TemplateHelper
public class PlaywrightGeneralHelper {


    public static String getNameForEnv(Application application) {
        return application.getModelName().toUpperCase() + "_" + application.getName().toUpperCase();
    }

    public static String pathName(String fqName) {
        return fqName
                .replaceAll("\\.", "__")
                .replaceAll("::", "__")
                .replaceAll("#", "__")
                .replaceAll("/", "__")
                .replaceAll("([a-z])([A-Z]+)", "$1_$2")
                .toLowerCase();
    }

    public static String testName(Application application) {
        return pathName(application.getModelName() + "::" + rootPathForApp(application));
    }

    public static String getActorNameForAppUrl(Application application) {
        return application.getModelName() + "/" + application.getName();
    }

    public static String rootPathForApp(Application app) {
        if(app.getActor().getPackageNameTokens().size() == 0) {
            return app.getActor().getSimpleName();
        }
        return String.join("/", app.getActor().getPackageNameTokens())
                .concat("/")
                .concat(app.getActor().getSimpleName());
    }

    public static String getActorFqNameForApiUrl(Application application) {
        return application.getModelName() + "/" + rootPathForApp(application);
    }

    public static String upperCase(String name) {
        return name.toUpperCase();
    }


}
