/** The screens of the app, each with the name in the identifier that its title carries on both platforms. */
export const Screen = {
	welcome: "welcome",
	transportMode: "transportMode",
	equipmentReadiness: "equipmentReadiness",
	serviceArea: "serviceArea",
	weeklyHours: "weeklyHours",
	capacitySummary: "capacitySummary",
	setupComplete: "setupComplete",
} as const;

export type Screen = (typeof Screen)[keyof typeof Screen];
