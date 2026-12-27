# Evaluation: evaluation

Model: llama3.2. Tickets: 30. Failed calls, counted as wrong: 0.

## About this run

This is the first and only run on these 30 tickets (labels committed before it in `5b6d3b8`). Thresholds, prompts and labels were not changed afterwards. This section and the draft review were added after the run; the rest is generated.

- **The tickets and the help articles have the same author**, so they use similar words. Real users would probably get lower scores.
- **Some tickets resemble the example tickets** that the AI can find, for instance eval-17, eval-22 and eval-25.
- One ticket is worth 3.3 points, so small differences mean little.

## Results

| | Correct | Most common label |
|---|---|---|
| Category | 25 of 30 (83%) | 7 of 30 (23%) |
| Priority | 22 of 30 (73%) | 10 of 30 (33%) |
| Right article first | 27 of 30 (90%) | |
| Right article in the top 3 | 27 of 30 (90%) | |

For a ticket without a matching article, finding nothing is correct.

Average time: 4.9 s to classify, 14.7 s to draft.

| Ticket | Category | Priority | Articles found | Best score |
|---|---|---|---|---|
| eval-1: Password link no longer works | ACCOUNT | MEDIUM | reset-password | 0.78 |
| eval-2: Too many wrong passwords | ACCOUNT | **URGENT**, expected HIGH | locked-account | 0.77 |
| eval-3: Getting a new phone next week | **OTHER**, expected ACCOUNT | LOW | sign-in-codes | 0.76 |
| eval-4: Marketing photos | **SOFTWARE**, expected ACCOUNT | LOW | **none**, expected folder-access | 0.00 |
| eval-5: I think I fell for a fake email | **NETWORK**, expected ACCOUNT | URGENT | report-phishing | 0.72 |
| eval-6: Somebody used my account | ACCOUNT | **LOW**, expected URGENT | reset-password | 0.69 |
| eval-7: Locked out several times a day | ACCOUNT | MEDIUM | locked-account | 0.81 |
| eval-8: Laptop does not react | HARDWARE | **URGENT**, expected HIGH | laptop-power, external-screen | 0.79 |
| eval-9: Battery is empty after an hour | HARDWARE | MEDIUM | **laptop-power**, expected none | 0.80 |
| eval-10: Big screen not found after moving desks | HARDWARE | MEDIUM | external-screen | 0.76 |
| eval-11: Paper jam in 3.07 | HARDWARE | MEDIUM | printer-problems | 0.74 |
| eval-12: Left my work phone in a taxi | **OTHER**, expected HARDWARE | **LOW**, expected URGENT | lost-device | 0.67 |
| eval-13: Headset | HARDWARE | LOW | none | 0.00 |
| eval-14: Barcode scanners stopped | HARDWARE | URGENT | none | 0.00 |
| eval-15: Editing PDF files | SOFTWARE | LOW | **none**, expected install-software | 0.00 |
| eval-16: Photo program will not let me in | SOFTWARE | **MEDIUM**, expected HIGH | software-licence | 0.77 |
| eval-17: Spreadsheet hangs when sorting | SOFTWARE | MEDIUM | program-crashes | 0.75 |
| eval-18: Accounting program does not start for anyone | **ACCOUNT**, expected SOFTWARE | URGENT | none | 0.00 |
| eval-19: Menus in French | SOFTWARE | LOW | none | 0.00 |
| eval-20: Cannot send email | SOFTWARE | HIGH | mailbox-full | 0.77 |
| eval-21: Tidying up old email | SOFTWARE | LOW | mailbox-full | 0.74 |
| eval-22: VPN does not connect at home | NETWORK | **MEDIUM**, expected HIGH | vpn | 0.80 |
| eval-23: VPN on a business trip | NETWORK | LOW | vpn | 0.77 |
| eval-24: Wifi drops in meeting room 4.11 | NETWORK | MEDIUM | wifi | 0.72 |
| eval-25: Whole office without wifi | NETWORK | URGENT | wifi | 0.76 |
| eval-26: Internet for a visitor | NETWORK | **MEDIUM**, expected LOW | wifi | 0.69 |
| eval-27: Flickering light | OTHER | **LOW**, expected MEDIUM | none | 0.00 |
| eval-28: Dishwasher | OTHER | LOW | none | 0.00 |
| eval-29: Water from the ceiling | OTHER | URGENT | none | 0.00 |
| eval-30: Place for my bike | OTHER | LOW | none | 0.00 |

## Draft review

Written by the project's AI coding assistant after reading each draft next to its sources. It is one reader's judgement, not a score. 22 tickets got a draft; the other 8 had no source.

| Finding | Drafts |
|---|---|
| Missing safety step | 1: eval-6 |
| Invented or copied claims, or promises nobody has made | 8: eval-8, 9, 14, 17, 21, 22, 25, 27 |
| Wrong or useless advice, nothing invented | 3: eval-7, 24, 26 |
| No problem, or only a small one | 10: eval-1, 2, 3, 5, 10, 11, 12, 16, 20, 23 |

- **eval-6** (somebody used my account): says to change the password, but not to tell the security team. The AI also rated this ticket Low instead of Urgent. The other two security tickets, eval-5 and eval-12, do say to call extension 555.
- **eval-8** (laptop does not react): claims that the user already tried two steps they never mentioned, and promises to send a technician. It leaves out the loan laptop.
- **eval-9** (battery): claims that the user already tried a step, and adds advice about calibrating the battery that is in no source.
- **eval-14, eval-25** (outages): promise an investigation and an update. The prompt itself asks the model to say that the outage is being escalated. eval-25 also tells users not to connect to any network, without a reason.
- **eval-17, eval-22**: copy details from an earlier ticket: a report and a chart add-in, and a hotel network although the user is at home.
- **eval-21** (old email): describes steps that are not in the article.
- **eval-27** (ceiling light): mentions another user's ticket about a monitor and promises a solution.
- **eval-7** leaves out the actual fix, updating the old password on other devices. **eval-24** suggests the cable the user already uses. **eval-26** calls the person who asked a visitor.

## Drafts

### eval-1: Password link no longer works

> I asked for a new password this morning, but when I opened the email after lunch the link had expired. I am still signed in on my laptop, so I can go on for now.

You had requested a new password link, but it expired after 30 minutes. This is expected behavior, as the link is only valid for 30 minutes. You can try requesting a new password link again, and it should be valid for the next 30 minutes.

### eval-2: Too many wrong passwords

> I mistyped my password a few times and now it says that my account is locked. I have to hand in a report before noon today.

You've entered your password incorrectly a few times, which has triggered the account lockout policy. The account will unlock automatically after 15 minutes, so wait for that time to pass before trying again. If the account remains locked, a device associated with an old password might be causing the issue. Please check your phone, mail app, or VPN profile to see if an old password is still in use.

### eval-3: Getting a new phone next week

> What do I have to do so that I can still approve my sign-ins on the new phone?

You will need to set up sign-in codes on your new phone. Since sign-in codes come from the authenticator app and do not move to a new phone by themselves, you will need to scan the code from your old phone using the new phone's authenticator app. If you no longer have the old phone, you will need to verify your identity on a video call before resetting the codes.

### eval-5: I think I fell for a fake email

> I opened an attachment from a supplier I do not know and typed my password into the window that came up.

You should change your password immediately. According to our help article, if you've already clicked a link or entered your password on a suspicious email, you should change your password right away and call the security team on extension 555.

### eval-6: Somebody used my account

> My password was on a note on my desk. Yesterday somebody signed in as me while I was at lunch.

You should change your password immediately. According to our help article, you can do this by choosing "Forgot password" on the sign-in page and entering your work email address. The link we send works for 30 minutes. Please pick a password of at least 14 characters that you have not used before.

### eval-7: Locked out several times a day

> Since I changed my password on Monday, my account gets locked two or three times a day. A quarter of an hour later it works again.

You've changed your password on Monday, which is why your account is locking multiple times a day. The account locks after five wrong passwords, and it unlocks after 15 minutes. Since you're getting locked out multiple times a day, it's likely that the issue is still related to the old password. Try waiting 15 minutes before trying to log in again, and see if the issue persists.

### eval-8: Laptop does not react

> Nothing happens when I press the power button, not even with the charger connected. I have no other computer to work on.

You have tried unplugging the charger and holding the power button for 20 seconds, but the laptop still doesn't react. Since you have no other computer to work on, we are escalating the outage. We will send a technician to your location to assist you further.

### eval-9: Battery is empty after an hour

> My laptop only lasts an hour without the charger. At my desk it is fine.

You have tried unplugging the charger and plugging it back in, which is the first step in the Help article for a laptop that won't charge. Since your laptop is fine at your desk, it's possible that the issue is related to the battery itself. You can try to calibrate the battery by letting it drain to 0% and then charging it to 100%. If the battery still drains quickly, you may need to bring it to the IT desk for further assistance.

### eval-10: Big screen not found after moving desks

> My laptop does not see the big screen when I connect it through the dock at my new desk. I am using the small screen for now.

You are experiencing issues with your big screen not being detected after connecting it through the dock at your new desk. First, try unplugging the dock for 30 seconds and connecting it again, then press Windows+P and choose "Extend". If the screen works when connected directly to the laptop, the dock is faulty and the IT desk will replace it. If this doesn't work, we will look into it further.

### eval-11: Paper jam in 3.07

> A sheet is stuck in the printer in room 3.07 and I cannot get it out. I am printing on another floor for now.

To resolve the paper jam in room 3.07, try opening only the front cover of the printer. This should allow you to access the jammed sheet. If the jam persists, you may need to contact the helpdesk to request assistance with removing the jam.

### eval-12: Left my work phone in a taxi

> I forgot my work phone in a taxi last night, and the taxi company has not found it.

You should call the security team on extension 555 as soon as possible to report the lost phone. They will lock the device and erase it remotely. Then, change your password.

### eval-14: Barcode scanners stopped

> All barcode scanners in the warehouse stopped at the same moment. The whole shift is standing still.

We are escalating the outage of all barcode scanners in the warehouse. This is a widespread issue affecting multiple devices, so we will focus on resolving the problem at the system level. 

Please note that you will not be able to use your barcode scanner until the issue is resolved. We will investigate the cause of the outage and provide an update as soon as possible.

### eval-16: Photo program will not let me in

> The photo program says that my licence has expired and then closes. The brochure has to go to the printing company today.

You need to sign out of the photo program and sign in again with your work email address. This should resolve the issue. If the message persists, please let us know which program it is.

### eval-17: Spreadsheet hangs when sorting

> The spreadsheet program stops responding when I sort a long list. After a restart I can go on.

You can try holding Ctrl while starting the spreadsheet program to open it without add-ins. This may help you load the report without the chart add-in causing issues. If that doesn't work, you can try switching the add-ins off one by one to find the cause of the problem.

### eval-20: Cannot send email

> It says that my mailbox is full and my emails do not go out. I promised two customers a quote for today.

To resolve the issue, try emptying the Deleted Items folder first, then sort by size and delete large attachments that you have saved elsewhere. This may help free up space in your mailbox. If you have email older than two years that you can move to the online archive, do so. This can take an hour before email arrives again.

### eval-21: Tidying up old email

> I would like to move email from a few years ago out of my inbox. What is the best way to do that?

You can use the "Online archive" option to move email older than two years. This will move the email to a separate archive folder, allowing you to free up space in your inbox. Please go to your inbox, select the email you want to archive, and choose "Online archive". This process can take an hour before the email is actually moved.

### eval-22: VPN does not connect at home

> I am working from home. The VPN never gets past "Connecting", and I need a contract from the shared drive for a meeting this afternoon.

You are experiencing issues connecting to the VPN at home. The most likely cause is that the hotel network is blocking VPN, as seen in a previous issue. Try using your phone as a hotspot to connect to the VPN. This should normally work right away.

### eval-23: VPN on a business trip

> I am travelling next week and only want to read my email. Do I need the VPN for that?

You don't need the VPN to access your email. According to our help article, you only need the VPN for shared drives and the finance system. Since you only want to read your email, you can access it without the VPN.

### eval-24: Wifi drops in meeting room 4.11

> The wifi in room 4.11 drops every few minutes. With a cable it works.

Since the wifi drops every few minutes in room 4.11, try using a cable to connect to the network. If the issue persists, we will escalate the outage to investigate further.

### eval-25: Whole office without wifi

> The wifi has been down in our whole branch office since eight. We had to send people home.

Since the whole office is without wifi, we are escalating the outage. Please do not attempt to connect to any network. We will investigate the cause of the outage and notify you as soon as it is resolved.

### eval-26: Internet for a visitor

> A customer is visiting us on Thursday and needs internet for a presentation. Which network can they use?

You can use the "Office-Guest" network, but it does not reach internal systems. This network is intended for visitors like yourself.

### eval-27: Flickering light

> The ceiling light above my desk flickers all day. I can work, but it gives me a headache.

The issue with the ceiling light above your desk is not related to the docking station, as it's a separate device. The reference text for the earlier ticket about the flickering monitor does not apply to this situation. I will look into the cause of the flickering ceiling light and provide a solution.
