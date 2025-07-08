package hu.blackbelt.judo.ui.generator.playwright;

/*-
 * #%L
 * JUDO UI React Frontend Generator
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;
import hu.blackbelt.judo.meta.ui.*;
import hu.blackbelt.judo.meta.ui.data.*;
import lombok.extern.java.Log;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.xmi.XMIResource;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.ui.generator.react.UiActionsHelper.isActionDefinitionCRUDCommand;
import static hu.blackbelt.judo.ui.generator.react.UiPageContainerHelper.containerComponentName;
import static hu.blackbelt.judo.ui.generator.react.UiTableHelper.isTableTag;
import static java.util.Arrays.stream;

@Log
@TemplateHelper
public class VisualElementHelper {
    public static final String NAME_SPLITTER = "::";

    public static String visualElementName(VisualElement element) {
        String[] splitted = element.getName().split(NAME_SPLITTER);
        return  stream(splitted)
                .map(StringUtils::capitalize)
                .collect(Collectors.joining()) + "_Id";
    }

    public static String containerName(VisualElement element) {
        String[] splitted = element.getName().split(NAME_SPLITTER);
        return  String.join("_", splitted)
                .replaceAll("([a-z])([A-Z]+)", "$1_$2");
    }

    public static void collectVisualElementsMatchingCondition(VisualElement root, Predicate<VisualElement> condition, Collection<VisualElement> matches) {
        if (root == null || condition == null) {
            return;
        }

        if (condition.test(root)) {
            matches.add(root);
        }

        if (root instanceof Container container) {
            for (VisualElement child: container.getChildren()) {
                collectVisualElementsMatchingCondition(child, condition, matches);
            }
            ButtonGroup abg = container.getActionButtonGroup();
            if (abg != null) {
                collectVisualElementsMatchingCondition(abg, condition, matches);
            }
        }

        if (root instanceof TabController tabController) {
            for (Tab tab: tabController.getTabs()) {
                collectVisualElementsMatchingCondition(tab.getElement(), condition, matches);
            }
        }

        if (root instanceof ButtonGroup buttonGroup) {
            for (Button button: buttonGroup.getButtons()) {
                collectVisualElementsMatchingCondition(button, condition, matches);
            }
        }
    }

    public static List<VisualElement> collectVisualElements(VisualElement container) {
        List<VisualElement> matches = new ArrayList<>();
        collectVisualElementsMatchingCondition(container, (v) -> !(v instanceof Flex), matches);
        return matches.stream()
                .sorted(Comparator.comparing(VisualElement::getFQName))
                .collect(Collectors.toList());
    }

    public static String getXMIID(EObject element) {
        return ((XMIResource)element.eResource()).getID(element);
    }

}
