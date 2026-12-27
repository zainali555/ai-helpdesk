# Evaluation: development

Model: llama3.2. Tickets: 21. Failed calls, counted as wrong: 0.

| | Correct | Most common label |
|---|---|---|
| Category | 19 of 21 (90%) | 13 of 21 (62%) |
| Priority | 14 of 21 (67%) | 9 of 21 (43%) |
| Right article first | 19 of 21 (90%) | |
| Right article in the top 3 | 19 of 21 (90%) | |

For a ticket without a matching article, finding nothing is correct.

Average time: 5.1 s to classify, 14.1 s to draft.

| Ticket | Category | Priority | Articles found | Best score |
|---|---|---|---|---|
| dev-1: Codes go to my old phone | ACCOUNT | **URGENT**, expected HIGH | sign-in-codes | 0.82 |
| dev-2: Access to the design folder | ACCOUNT | LOW | folder-access | 0.75 |
| dev-3: Printer on floor 2 prints stripes | HARDWARE | MEDIUM | printer-problems | 0.76 |
| dev-4: Laptop was stolen on the train | HARDWARE | URGENT | lost-device | 0.69 |
| dev-5: Presentation program freezes | SOFTWARE | MEDIUM | program-crashes | 0.72 |
| dev-6: VPN refuses my new password | NETWORK | **URGENT**, expected HIGH | vpn | 0.75 |
| dev-7: No internet on the third floor | NETWORK | URGENT | wifi | 0.68 |
| dev-8: Vending machine took my money | OTHER | LOW | none | 0.00 |
| dev-9: Office chair is broken | **HARDWARE**, expected OTHER | MEDIUM | none | 0.00 |
| dev-10: My seat will not stay up | OTHER | **LOW**, expected MEDIUM | none | 0.00 |
| dev-11: Parking space | OTHER | LOW | none | 0.00 |
| dev-12: Coffee machine leaks | OTHER | LOW | none | 0.00 |
| dev-13: Question about my payslip | OTHER | LOW | none | 0.00 |
| dev-14: Holiday request | OTHER | LOW | none | 0.00 |
| dev-15: Lost umbrella | OTHER | LOW | none | 0.00 |
| dev-16: Window does not close | OTHER | **LOW**, expected MEDIUM | **program-crashes, external-screen**, expected none | 0.67 |
| dev-17: Lift is stuck | OTHER | **LOW**, expected MEDIUM | **printer-problems**, expected none | 0.68 |
| dev-18: New business cards | OTHER | LOW | none | 0.00 |
| dev-19: Lunch for a meeting | OTHER | LOW | none | 0.00 |
| dev-20: Entrance card does not open the door | OTHER | **LOW**, expected MEDIUM | none | 0.00 |
| dev-21: My mobile was stolen. | **OTHER**, expected HARDWARE | **LOW**, expected URGENT | lost-device | 0.66 |

## Drafts

### dev-1: Codes go to my old phone

> I got a new phone and gave the old one back last week. Now I cannot sign in because the codes do not reach me. I cannot work at all.

You are experiencing issues with sign-in codes not reaching your new phone. According to our help article, sign-in codes come from the authenticator app and do not move to a new phone by themselves. Since you no longer have the old phone, we need to verify your identity on a video call before resetting the codes. I will escalate this issue to our security team to investigate further.

### dev-2: Access to the design folder

> I start helping the design team next month. How do I get into their folder?

To access the design folder, you will need to request access from the owner. Right-click the folder and choose "Request access". You should then send an email explaining why you need access and the owner will usually respond within one working day. The helpdesk cannot grant access without the owner's approval.

### dev-3: Printer on floor 2 prints stripes

> All pages from the printer in room 2.20 have grey stripes. We can read them, but we cannot give them to customers and have to walk to floor 3.

You are experiencing issues with the printer in room 2.20, where all pages are printing with grey stripes. According to our reference text, for blank or striped pages, you should tell the helpdesk the room number so that the toner can be replaced. We will send someone to replace the toner in the printer.

### dev-4: Laptop was stolen on the train

> My bag with my work laptop was stolen on the train an hour ago. There are customer files on it.

You should report the incident to the police and send the report number to the helpdesk as soon as possible. This will help us to verify the theft and take necessary actions. Please also change your password immediately.

### dev-5: Presentation program freezes

> The presentation program freezes when I add a picture. I restart it several times a day and it slows me down.

To troubleshoot the issue with the presentation program freezing when adding a picture, try holding Ctrl while starting the program. This may help it open without add-ins, which could resolve the freezing issue. If that doesn't work, you can try switching the add-ins off one by one to find the cause.

### dev-6: VPN refuses my new password

> I changed my password yesterday. Since then the VPN says that sign-in failed, so I cannot reach the finance system. The invoices have to go out today.

You changed your password yesterday, but the VPN still refuses to connect. Try removing the saved profile and signing in again. If that doesn't work, try using a phone hotspot to see if the issue is with your network connection. If the VPN still doesn't connect, I will look into it further.

### dev-7: No internet on the third floor

> The wifi disappeared on the whole third floor ten minutes ago. None of us can work.

Since the whole third floor has lost wifi, we are escalating the outage. Please do not attempt to connect to the wifi. We are investigating the cause of the outage and will notify you as soon as it is resolved.

### dev-16: Window does not close

> The window next to my desk does not close any more and it rains in.

You are experiencing an issue with a window not closing. The most likely cause is that the program is crashing or freezing. Try closing the program completely, using Task Manager if needed, and restarting your laptop. Install any updates from the Software Center.

### dev-17: Lift is stuck

> The lift stops between the first and second floor and the doors stay shut.

To resolve the issue with the lift, try opening the lift's control panel and checking the buttons for any blockages or damage. If the problem persists, contact the facilities team to assist with the lift's maintenance.

### dev-21: My mobile was stolen.

> It got snatched while I was riding in the bus.

You should report the incident to the police and send the report number to the helpdesk. This is a theft, so you should also report it to the security team on extension 555 as soon as possible. You will need to provide proof of the theft to the IT desk to borrow a replacement mobile.
