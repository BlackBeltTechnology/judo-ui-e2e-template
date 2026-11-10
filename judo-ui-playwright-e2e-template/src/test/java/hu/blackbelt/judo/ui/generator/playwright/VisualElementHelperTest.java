package hu.blackbelt.judo.ui.generator.playwright;

import hu.blackbelt.judo.meta.ui.Application;
import hu.blackbelt.judo.meta.ui.NavigationController;
import hu.blackbelt.judo.meta.ui.NavigationItem;
import hu.blackbelt.judo.meta.ui.Button;
import hu.blackbelt.judo.meta.ui.OpenCreateFormActionDefinition;
import hu.blackbelt.judo.meta.ui.PageContainer;
import hu.blackbelt.judo.meta.ui.UiFactory;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VisualElementHelperTest {

    @Test
    void generatesButtonActionTypes() {
        XMIResourceImpl resource = new XMIResourceImpl();
        PageContainer page = UiFactory.eINSTANCE.createPageContainer();
        page.setName("Actor::Customer::Form");
        resource.getContents().add(page);
        resource.setID(page, "form-page");

        Button button = UiFactory.eINSTANCE.createButton();
        button.setName("Actor::Customer::Create");
        button.setLabel("Create");
        page.getChildren().add(button);
        resource.setID(button, "create-button");

        OpenCreateFormActionDefinition actionDefinition = UiFactory.eINSTANCE.createOpenCreateFormActionDefinition();
        actionDefinition.setName("Actor::Customer::OpenCreateForm");
        resource.getContents().add(actionDefinition);
        button.setActionDefinition(actionDefinition);

        String generated = VisualElementHelper.getTsObjectExport(page);
        org.junit.jupiter.api.Assertions.assertTrue(generated.contains("actionType: \"OpenCreateFormActionDefinition\""));
    }

    @Test
    void generatesOpaqueNavigationModelIdentities() {
        XMIResourceImpl resource = new XMIResourceImpl();
        Application application = UiFactory.eINSTANCE.createApplication();
        application.setName("Actor");
        resource.getContents().add(application);

        NavigationController controller = UiFactory.eINSTANCE.createNavigationController();
        controller.setName("Actor::NavigationController");
        application.setNavigationController(controller);

        NavigationItem item = UiFactory.eINSTANCE.createNavigationItem();
        item.setName("Actor::transferObjectA::NavigationItem");
        item.setLabel("TransferObjectA");
        controller.getItems().add(item);
        resource.setID(item, "Actor/(esm/_menu::+/=())/AccessMenuNavigationItemTable");

        assertEquals("""
                export const NavigationItems = {
                  transferObjectA: {
                    id: "Actor/(esm/_menu::+/=())/AccessMenuNavigationItemTable",
                    label: "TransferObjectA"
                  }
                };
                """, VisualElementHelper.getTsNavigationExport(application));
    }

    @Test
    void quotesNavigationKeysThatAreNotTypeScriptIdentifiers() {
        XMIResourceImpl resource = new XMIResourceImpl();
        Application application = UiFactory.eINSTANCE.createApplication();
        application.setName("Actor");
        resource.getContents().add(application);

        NavigationController controller = UiFactory.eINSTANCE.createNavigationController();
        controller.setName("Actor::NavigationController");
        application.setNavigationController(controller);

        // Menu operation items are named with a slash, which is not a legal bare object key.
        NavigationItem item = UiFactory.eINSTANCE.createNavigationItem();
        item.setName("menuItemOperation/createRandomGardener");
        item.setLabel("Create random gardener");
        controller.getItems().add(item);
        resource.setID(item, "Actor/(esm/_op)/MenuItemOperation");

        assertEquals("""
                export const NavigationItems = {
                  "menuItemOperation/createRandomGardener": {
                    id: "Actor/(esm/_op)/MenuItemOperation",
                    label: "Create random gardener"
                  }
                };
                """, VisualElementHelper.getTsNavigationExport(application));
    }
}
