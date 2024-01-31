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

    public static String getWidgetTemplateForPO(VisualElement visualElementType) {
        String componentsLocation = "actor/cypress/support/widgets/";

        return componentsLocation + visualElementType.eClass().getInstanceClass().getSimpleName().toLowerCase() + ".hbs";
    }

    public static String getWidgetTemplateForEditPO(VisualElement visualElementType) {
        String componentsLocation = "actor/cypress/support/widgets/";
        String widgetTemplate = visualElementType.eClass().getInstanceClass().getSimpleName().toLowerCase();

        if(widgetTemplate.equals("textinput")
                || widgetTemplate.equals("numericinput")
                || widgetTemplate.equals("switch")
                || widgetTemplate.equals("timeinput")
                || widgetTemplate.equals("datetimeinput")
                || widgetTemplate.equals("dateinput") ) {
            return componentsLocation + "edit" + widgetTemplate + ".hbs";
        }

        return "";
    }

    public static String getWidgetTemplateName(VisualElement visualElementType) {
        return visualElementType.eClass().getInstanceClass().getSimpleName().toLowerCase();
    }

//    public static String getActionFileName(Action action) {
//        String actionPath = pageActionPathSuffix(action);
//        String converted = actionPath;
//
//        if (actionPath.contains("/")) {
//            int lastSlashPosition = actionPath.lastIndexOf("/");
//            String trail = actionPath.substring(lastSlashPosition + 1);
//            converted = StringUtils.capitalize(trail);
//        } else {
//            converted = StringUtils.capitalize(converted);
//        }
//
//        return converted;
//    }

    public static boolean stringsAreEqual(String a, String b) {
        return a.equals(b);
    }


    public static String getActionName(Action action) {
        String[] splittedName = action.getName().split("#");
        return splittedName[splittedName.length - 1];
    }

    public static String clearSpaces(String string) {
        if(string != null) {
            return string.replaceAll("\\s", "");
        } else {
            return "";
        }
    }

    public static boolean filterTypeIsString(Filter filter) {
        return getFilterTypeForFilter(filter) == "string";
    }

    public static boolean filterTypeIsNumeric(Filter filter) {
        return getFilterTypeForFilter(filter) == "numeric";
    }

    public static boolean attributeTypeIsString(AttributeType attributeType) {
        return getFilterTypeForAttribute(attributeType) == "string";
    }

    public static boolean attributeTypeIsNumeric(AttributeType attributeType) {
        return getFilterTypeForAttribute(attributeType) == "numeric";
    }

    public static boolean attributeTypeIsBoolean(AttributeType attributeType) {
        return getFilterTypeForAttribute(attributeType) == "trinaryLogic";
    }

    public static String getApplicationName(Application application) {
        String[] appName = application.getName().split("::");
        if (appName.length > 0) {
            return appName[0];
        }

        return "";
    }

    public static String getActorNameForUrl(Application application) {
        String[] appName = application.getName().split("::");
        if (appName.length > 1) {
            return appName[0].toLowerCase() + "__" + appName[1].toLowerCase();
        }

        return "";
    }

    public static Collection<ClassType> getClassTypes(Application application) {
        return application.getDataElements().stream()
                .filter(i -> i instanceof ClassType)
                .map(i -> (ClassType) i)
                .filter(i -> !i.isIsActor())
                .sorted(Comparator.comparing(NamedElement::getFQName))
                .collect(Collectors.toList());
    }

    public static String unsafeVariable(String fqName) {
        return className(fqName);
    }

    public static String className(String fqName) {
        if(fqName == null) {
            return null;
        }

        if(!fqName.contains("::")) {
            return fqName;
        }

        String[] splittedfqName = fqName.split("::");
        return splittedfqName[splittedfqName.length - 1];
    }

    public static boolean dataTypeIsTimestampType(DataType dataType) {
        return dataType instanceof TimestampType;
    }

    public static String typescriptType(DataType dataType) {
        int a = 5;
        if (dataType instanceof EnumerationType) {
            return restParamName((EnumerationType) dataType);
        } else if (dataType instanceof NumericType) {
            return "number";
        } else if (dataType instanceof BooleanType) {
            return "boolean";
        } else if (dataType instanceof TimeType) {
            return "string";
        } else if (dataType instanceof DateType) {
            return "string";
        } else if (dataType instanceof TimestampType) {
            return "string";
        } else if (dataType instanceof StringType) {
            return "string";
        } else {
            return "any";
        }
    }

    public static Collection<EnumerationType> getEnumerationTypes(Application application) {
        return application.getDataTypes().stream()
                .filter(i -> i instanceof EnumerationType)
                .map(i -> (EnumerationType) i).collect(Collectors.toList());
    }

    public static String getComparisonType(DataType dataType) {
        String tsType = typescriptType(dataType);

        if(tsType.equals("string")) {
            return "stringComparisons";
        } else if (tsType.equals("number")) {
            return "numberComparisons";
        }

        return "";
    }

//    public static String getPageTypePathWithoutActor(PageDefinition page) {
//        String pageType = page.getPageType().toString().toLowerCase();
//        String suffix = page.getIsPageTypeDashboard() ? "" : pageType;
//        if (page.getDataElement() instanceof RelationType) {
//            RelationType dataElement = (RelationType) page.getDataElement();
//            return getFeaturePath(dataElement).concat(suffix).replaceAll("/", "");
//        } else if (page.getDataElement() instanceof OperationParameterType) {
//            return String.join("/", getPagePathTokens(page)).replaceAll("/", "");
//        }
//
//        return suffix.replaceAll("/", "");
//    }
}
