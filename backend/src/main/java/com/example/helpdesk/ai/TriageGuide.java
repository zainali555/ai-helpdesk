package com.example.helpdesk.ai;

/** What each category and priority means. The evaluation labels follow the same definitions. */
final class TriageGuide {

	static final String CATEGORIES = """
			ACCOUNT: passwords, sign-in codes, locked accounts, permission to use a folder or system
			HARDWARE: physical devices such as laptops, screens, printers, phones and docking stations
			SOFTWARE: installing, updating or using a program, error messages, licences
			NETWORK: wifi, VPN and internet connections
			OTHER: anything that is not about IT, such as the building, furniture or catering""";

	static final String PRIORITIES = """
			URGENT: several people cannot work, or there is a security risk such as theft or a leaked password
			HIGH: only one person is affected, and they cannot work at all or have a deadline today
			MEDIUM: something is broken, but the person can still work
			LOW: nothing is broken, or it can wait: a question, a request, a small annoyance""";

	private TriageGuide() {
	}

}
