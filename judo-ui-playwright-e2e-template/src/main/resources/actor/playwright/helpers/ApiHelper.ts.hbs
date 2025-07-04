import { Locator, expect, type Page } from '@playwright/test';

export class ApiHelper {
    regex : RegExp = new RegExp(".*"+ (process.env.APP_URL || 'http://localhost:8181' ) + "/api/ActionGroupTest/God/God" + ".*");

    triggerAndWait(page : Page, locator: Locator ) : Promise<any> {
        return Promise.all([page.waitForResponse(this.regex), locator.click()])
    }

    triggerAndWaitWithRegex(page : Page, locator : Locator, regex : RegExp) : Promise<any> {
        return Promise.all([page.waitForResponse(regex), locator.click()])
    }

    triggerAndWaitWithAction(page : Page, promise : Promise<void>, regex : RegExp) : Promise<any> {
        return Promise.all([page.waitForResponse(regex), promise])
    }

    gotoWithWait(page : Page) : Promise<any> {
        return Promise.all([page.waitForResponse(/.*judo-color-logo.png$/), page.goto('')]);
    }
}

