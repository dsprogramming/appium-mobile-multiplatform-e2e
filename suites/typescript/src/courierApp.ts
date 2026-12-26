import assert from "node:assert/strict";
import { setTimeout as pause } from "node:timers/promises";
import type { Browser } from "webdriverio";
import type { Launch } from "./launch.ts";
import type { Orientation, Platform } from "./platform.ts";
import { Screen } from "./screen.ts";

const PATIENCE = 60_000;
const REACTION = 3_000;
const MOST_SWIPES = 12;
const MOST_TRIES = 3;

/**
 * What a courier can do in the app and see on the screen.
 *
 * Every element is found by an identifier that all platforms share, so this class is the same for each of them.
 */
export class CourierApp {
	private readonly platform: Platform;
	private readonly primaryAction: string;
	private readonly secondaryAction: string;
	private readonly estimate: string;
	private openDriver?: Browser;
	private previous?: Screen;

	constructor(platform: Platform) {
		this.platform = platform;
		this.primaryAction = platform.byIdentifier("onboarding.primaryAction");
		this.secondaryAction = platform.byIdentifier("onboarding.secondaryAction");
		this.estimate = platform.byIdentifier("onboarding.capacityEstimate");
	}

	get driver(): Browser {
		if (!this.openDriver) throw new Error("The scenario has not opened the app yet");
		return this.openDriver;
	}

	get isOpen(): boolean {
		return this.openDriver !== undefined;
	}

	// What a courier does.

	async open(launch: Launch = {}): Promise<void> {
		this.openDriver = await this.platform.open(launch);
		await this.expect(Screen.welcome);
	}

	async close(): Promise<void> {
		if (this.openDriver) await this.platform.close(this.openDriver);
	}

	async startPlanning(): Promise<void> {
		await this.expect(Screen.welcome);
		await this.tapPrimaryAction();
	}

	async chooseTransport(index: number): Promise<void> {
		await this.expect(Screen.transportMode);
		await this.tapOption(index);
		await this.tapPrimaryAction();
	}

	async confirmEquipment(items: number): Promise<void> {
		await this.expect(Screen.equipmentReadiness);
		for (let index = 0; index < items; index++) await this.tapOption(index);
		await this.tapPrimaryAction();
	}

	async changeTransport(): Promise<void> {
		await this.expect(Screen.equipmentReadiness);
		await this.driver.$(this.secondaryAction).click();
	}

	async chooseServiceArea(index: number): Promise<void> {
		await this.expect(Screen.serviceArea);
		await this.tapOption(index);
		await this.tapPrimaryAction();
	}

	/** Replaces what the field already holds, and continues. */
	async enterWeeklyHours(hours: string): Promise<void> {
		await this.typeWeeklyHours(hours);
		await this.tapPrimaryAction();
	}

	async typeWeeklyHours(hours: string): Promise<void> {
		await this.expect(Screen.weeklyHours);
		for (let attempt = 1; attempt <= MOST_TRIES; attempt++) {
			const field = await this.driver.$(this.platform.textField).getElement();
			await field.click();
			await field.clearValue();
			await field.addValue(hours);
			if (await this.happens(async () => (await this.enteredHours()) === hours, REACTION)) {
				await this.platform.finishTyping(this.driver);
				return;
			}
			// Text typed right after the field was cleared was seen to join the old one, so it is typed again, and the run says so.
			console.error(`Attempt ${attempt} to type ${hours} left ${await this.enteredHours()} in the field`);
		}
		assert.fail(`The field does not take ${hours}`);
	}

	async continueToNextStep(): Promise<void> {
		await this.tapPrimaryAction();
	}

	async finishSetup(): Promise<void> {
		await this.expect(Screen.capacitySummary);
		await this.tapPrimaryAction();
	}

	async startOver(): Promise<void> {
		await this.expect(Screen.capacitySummary);
		await this.driver.$(this.secondaryAction).click();
	}

	async planAnotherWeek(): Promise<void> {
		await this.expect(Screen.setupComplete);
		await this.tapPrimaryAction();
	}

	/** The Back button of the navigation bar on iOS, the system Back on Android, and Back of the browser on the web. */
	async goBack(): Promise<void> {
		await this.driver.back();
	}

	/** An iPhone keeps the app upright, while an Android phone and a browser rearrange the screen. */
	async turnTheDevice(orientation: Orientation): Promise<void> {
		await this.platform.turn(this.driver, orientation);
	}

	/** Selects or confirms one option without leaving the step. */
	async tapOption(index: number): Promise<void> {
		assert.ok(await this.scrollToOption(index), `Option ${index} of ${this.previous} cannot be scrolled into view`);
		for (let tap = 1; tap <= MOST_TRIES; tap++) {
			await this.driver.$(this.option(index)).click();
			if (await this.becomesChosen(this.option(index))) return;
			// A tap right after a screen opened was seen to get lost, so it is repeated, and the run says so.
			console.error(`Tap ${tap} on option ${index} of ${this.previous} chose nothing`);
		}
		assert.fail(`Option ${index} of ${this.previous} cannot be chosen`);
	}

	// What a courier should see.

	/**
	 * Waits until this screen is the only one, because two screens share identifiers while one replaces the other.
	 *
	 * A screen that is already open is not looked for again: its title may have been scrolled away.
	 */
	async expect(screen: Screen): Promise<void> {
		const left = this.previous;
		if (screen === left) return;
		await this.waitUntil(`the ${screen} screen is open`, () => this.isVisible(this.title(screen)));
		if (left) await this.waitUntil(`the ${left} screen is gone`, async () => !(await this.isVisible(this.title(left))));
		this.previous = screen;
	}

	async expectContinueAvailable(): Promise<void> {
		await this.waitUntil(`Continue is available on ${this.previous}`, () => this.canContinue());
	}

	async expectContinueUnavailable(reason: string): Promise<void> {
		assert.equal(await this.canContinue(), false, `Continue should not be available: ${reason}`);
	}

	/** The summary and the completion screen both show an estimate, for example "48 stops", so it is read only when one is left. */
	async expectEstimatedStops(stops: number): Promise<void> {
		await this.waitUntil("there is one estimate", async () => (await this.driver.$$(this.estimate).length) === 1);
		const estimate = await this.driver.$(this.estimate).getText();
		assert.equal(Number.parseInt(estimate, 10), stops, `The estimate on ${this.previous}`);
	}

	async expectEnteredHours(hours: string): Promise<void> {
		await this.expect(Screen.weeklyHours);
		await this.waitUntil(`the field holds ${hours}`, async () => (await this.enteredHours()) === hours);
	}

	/** Goes through the whole list and back, so neither end can be out of reach, with Continue staying where it is. */
	async expectEveryOptionCanBeScrolledTo(options: number): Promise<void> {
		for (let step = 0; step <= options; step++) {
			const index = step % options;
			assert.ok(await this.scrollToOption(index), `Option ${index} of ${this.previous} cannot be scrolled into view`);
			await this.expectContinueWithinReach();
		}
	}

	async expectContinueWithinReach(): Promise<void> {
		assert.ok(await this.isVisible(this.primaryAction), `Continue is out of reach on ${this.previous}`);
	}

	/** Going back from the finished plan leaves it finished on iOS and the web and leaves the app on Android, and never reopens the flow. */
	async expectNoWayBackToThePlan(): Promise<void> {
		await this.goBack();
		const reopened = await this.happens(() => this.isVisible(this.title(Screen.capacitySummary)), REACTION);
		assert.equal(reopened, false, "Back reopened the plan after it was finished");
	}

	// How it is done.

	private async enteredHours(): Promise<string> {
		return this.platform.enteredText(await this.driver.$(this.platform.textField).getElement());
	}

	private canContinue(): Promise<boolean> {
		return this.driver.$(this.primaryAction).isEnabled();
	}

	private async tapPrimaryAction(): Promise<void> {
		await this.expectContinueAvailable();
		await this.driver.$(this.primaryAction).click();
	}

	private becomesChosen(locator: string): Promise<boolean> {
		return this.happens(async () => this.platform.isChosen(await this.driver.$(locator).getElement()), REACTION);
	}

	/** Swipes towards the option until its middle is above the action, which stays at the bottom while the list scrolls. */
	private async scrollToOption(index: number): Promise<boolean> {
		for (let swipe = 0; swipe <= MOST_SWIPES; swipe++) {
			if (await this.isWithinReach(this.option(index))) return true;
			const isAbove = index === 0 || (await this.isWithinReach(this.option(index + 1)));
			await (isAbove ? this.swipe(0.4, 0.6) : this.swipe(0.6, 0.4));
		}
		return false;
	}

	private async isWithinReach(locator: string): Promise<boolean> {
		const bottom = await this.driver.$(this.primaryAction).getLocation("y");
		for (const element of await this.driver.$$(locator).getElements()) {
			if (!(await element.isDisplayed())) continue;
			const { y } = await element.getLocation();
			const { height } = await element.getSize();
			if (y + height / 2 < bottom) return true;
		}
		return false;
	}

	/** Drags one finger between two heights, given as shares of the window, and holds it at the end so the list does not glide on. */
	private async swipe(from: number, to: number): Promise<void> {
		const { width, height } = await this.driver.getWindowSize();
		const x = Math.floor(width / 2);
		await this.driver
			.action("pointer", { parameters: { pointerType: "touch" } })
			.move({ x, y: Math.floor(height * from), duration: 0 })
			.down()
			.move({ x, y: Math.floor(height * to), duration: 400 })
			.pause(200)
			.up()
			.perform();
	}

	private title(screen: Screen): string {
		return this.platform.byIdentifier(`onboarding.screen.${screen}`);
	}

	private option(index: number): string {
		return this.platform.byIdentifier(`onboarding.option.${index}`);
	}

	private async isVisible(locator: string): Promise<boolean> {
		for (const element of await this.driver.$$(locator).getElements()) {
			if (await element.isDisplayed()) return true;
		}
		return false;
	}

	private async waitUntil(what: string, condition: () => Promise<boolean>): Promise<void> {
		assert.ok(await this.happens(condition, PATIENCE), `Waited ${PATIENCE / 1000} s until ${what}`);
	}

	private async happens(condition: () => Promise<boolean>, timeout: number): Promise<boolean> {
		const deadline = Date.now() + timeout;
		do {
			try {
				if (await condition()) return true;
			} catch (error) {
				// The screen was redrawn between finding an element and asking about it.
				if (!(error instanceof Error && /stale element/i.test(`${error.name} ${error.message}`))) throw error;
			}
			await pause(200);
		} while (Date.now() < deadline);
		return false;
	}
}
