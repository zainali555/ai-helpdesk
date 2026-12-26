# Evaluation: development

Model: llama3.2. Tickets: 8. Failed calls, counted as wrong: 0.

| | Correct | Most common label |
|---|---|---|
| Category | 8 of 8 (100%) | 2 of 8 (25%) |
| Priority | 6 of 8 (75%) | 2 of 8 (25%) |
| Right article first | 8 of 8 (100%) | |
| Right article in the top 3 | 8 of 8 (100%) | |

For a ticket without a matching article, finding nothing is correct.

Average time: 5.1 s to classify, 15.1 s to draft.

| Ticket | Category | Priority | Articles found | Best score |
|---|---|---|---|---|
| dev-1: Codes go to my old phone | ACCOUNT | **URGENT**, expected HIGH | sign-in-codes, reset-password, software-licence | 0.82 |
| dev-2: Access to the design folder | ACCOUNT | LOW | folder-access, vpn, wifi | 0.75 |
| dev-3: Printer on floor 2 prints stripes | HARDWARE | MEDIUM | printer-problems, wifi | 0.76 |
| dev-4: Laptop was stolen on the train | HARDWARE | URGENT | lost-device | 0.69 |
| dev-5: Presentation program freezes | SOFTWARE | MEDIUM | program-crashes, printer-problems | 0.72 |
| dev-6: VPN refuses my new password | NETWORK | **URGENT**, expected HIGH | vpn, reset-password, locked-account | 0.75 |
| dev-7: No internet on the third floor | NETWORK | URGENT | wifi | 0.68 |
| dev-8: Vending machine took my money | OTHER | LOW | none | 0.00 |

## Drafts

### dev-1: Codes go to my old phone

> I got a new phone and gave the old one back last week. Now I cannot sign in because the codes do not reach me. I cannot work at all.

You are experiencing issues with sign-in codes not reaching your new phone. According to our help article, sign-in codes come from the authenticator app and do not move to a new phone by themselves. Since you no longer have the old phone, we will need to verify your identity on a video call before resetting the codes. Please be prepared to provide identification to proceed.

### dev-2: Access to the design folder

> I start helping the design team next month. How do I get into their folder?

To access the design folder, you will need to request access from the owner. Right-click the folder and choose "Request access". The owner will receive an email and usually responds within one working day.

### dev-3: Printer on floor 2 prints stripes

> All pages from the printer in room 2.20 have grey stripes. We can read them, but we cannot give them to customers and have to walk to floor 3.

You are experiencing issues with the printer in room 2.20, where all pages are printing with grey stripes. The most likely cause is a toner issue. According to our reference text, if the printer is blank or striped, we need to tell the helpdesk the room number so that the toner can be replaced. I will escalate this issue to our facilities team to arrange for a toner replacement.

### dev-4: Laptop was stolen on the train

> My bag with my work laptop was stolen on the train an hour ago. There are customer files on it.

You should report the incident to the police and send the report number to the helpdesk as soon as possible. This will help us to verify the theft and take necessary actions. Please also change your password immediately.

### dev-5: Presentation program freezes

> The presentation program freezes when I add a picture. I restart it several times a day and it slows me down.

To troubleshoot the issue with the presentation program freezing when adding a picture, try holding Ctrl while starting the program. This may open it without add-ins, which could resolve the issue. If that doesn't work, you can try switching the add-ins off one by one to find the cause.

### dev-6: VPN refuses my new password

> I changed my password yesterday. Since then the VPN says that sign-in failed, so I cannot reach the finance system. The invoices have to go out today.

You changed your password yesterday, but the VPN is still refusing to connect. Try removing the saved VPN profile and signing in again. If that doesn't work, try using a phone hotspot to see if the issue is with your network connection. If the VPN still doesn't work, I will look into it further.

### dev-7: No internet on the third floor

> The wifi disappeared on the whole third floor ten minutes ago. None of us can work.

Since the whole third floor has lost wifi, we are escalating the outage. Please do not attempt to connect to the wifi. We are investigating the cause of the outage and will notify you as soon as it is resolved.
