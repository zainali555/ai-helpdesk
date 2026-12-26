-- Made-up resolved tickets that the AI may use as examples. The file name sorts after
-- R__demo_users.sql, because the tickets belong to those users.
DO $$
DECLARE
    demo      RECORD;
    ticket_id BIGINT;
    author    BIGINT := (SELECT id FROM users WHERE email = 'uma@example.com');
    agent     BIGINT := (SELECT id FROM users WHERE email = 'amir@example.com');
BEGIN
    FOR demo IN SELECT * FROM (VALUES
        (1, 'Forgot my password after holiday', 'I am back after three weeks and cannot remember my password. I cannot sign in to anything.', 'ACCOUNT', 'HIGH',
         'Please choose "Forgot password" on the sign-in page. The link in the email works for 30 minutes. You can open it on your phone, because your mail app is still signed in.'),
        (2, 'Account locks every morning', 'Each morning my account is locked for a while. After that I can work normally.', 'ACCOUNT', 'MEDIUM',
         'Your old tablet was still trying your previous password. I have removed it from your account. If you still use the tablet, sign in on it again with your new password.'),
        (3, 'Read access to the budget folder', 'Could I get access to the budget folder? I will need it for next month''s planning.', 'ACCOUNT', 'LOW',
         'The owner of the budget folder has to approve this. Please right-click the folder and choose "Request access". She usually answers within a day.'),
        (4, 'Entered my password on a fake page', 'I clicked a link in an email about a parcel and typed in my password. Now I think it was fake.', 'ACCOUNT', 'URGENT',
         'Thank you for telling us quickly. Please change your password now. We have signed you out everywhere and the security team is checking your account.'),
        (5, 'Screen stays black', 'My laptop makes a sound but the screen stays black. I have no other computer, so I cannot do anything.', 'HARDWARE', 'HIGH',
         'Please hold the power button for 20 seconds and start the laptop again. If the screen stays black, come to room 1.05 and we will lend you a laptop.'),
        (6, 'Second monitor flickers', 'The monitor on my desk flickers every few minutes. I can use the laptop screen, but it is tiring.', 'HARDWARE', 'MEDIUM',
         'The cable of your docking station was damaged. We have put a new one on your desk. Please connect it to the port with the lightning symbol.'),
        (7, 'New mouse please', 'The wheel of my mouse is worn out. It still works, so there is no hurry.', 'HARDWARE', 'LOW',
         'You can pick up a new mouse at the IT desk in room 1.05, every working day between 9 and 16.'),
        (8, 'Label printer in the warehouse is dead', 'The label printer in the warehouse does not turn on. Nobody here can send out orders.', 'HARDWARE', 'URGENT',
         'We have brought a spare label printer to the warehouse and connected it. You can print labels again. The broken one goes back to the supplier.'),
        (9, 'Spreadsheet program closes by itself', 'The spreadsheet program closes when I open the sales report, which I must send before 5 pm today.', 'SOFTWARE', 'HIGH',
         'Please hold Ctrl while you start the program. It then opens without add-ins, and the report should load. The chart add-in is causing this and we will update it.'),
        (10, 'Drawing program asks for a licence', 'The drawing program shows a licence warning at every start. I can close it and go on.', 'SOFTWARE', 'MEDIUM',
         'Please sign out of the program and sign in again with your work email address. Your licence was renewed yesterday, but the program had not noticed.'),
        (11, 'Can I have a mind map tool?', 'I would like a program for mind maps. Is there one I can install?', 'SOFTWARE', 'LOW',
         'Yes, there is one in the Software Center, under "Diagrams". You can install it yourself, without administrator rights.'),
        (12, 'No wifi in the whole sales department', 'Since 9 o''clock nobody in the sales department has wifi. Twelve people are waiting.', 'NETWORK', 'URGENT',
         'The access point for your department had lost power. It is running again. Please switch wifi off and on once if your laptop does not connect by itself.'),
        (13, 'VPN stays on connecting in hotel', 'I am in a hotel and the VPN never connects. I need the finance system for a meeting this afternoon.', 'NETWORK', 'HIGH',
         'The hotel network probably blocks VPN. Please use your phone as a hotspot and connect again. That normally works right away.'),
        (14, 'Video calls stutter at my desk', 'My video calls stutter on wifi at my desk. In the meeting room it is fine.', 'NETWORK', 'MEDIUM',
         'Your laptop was connected to the guest network. Please forget "Office-Guest" and connect to "Office".'),
        (15, 'Meeting room is too cold', 'Room 3.12 is always cold. Can the heating be turned up?', 'OTHER', 'LOW',
         'The building team looks after the heating. I have passed on your message, and they will check the room this week.')
    ) AS t (number, title, description, category, priority, answer) ORDER BY number
    LOOP
        CONTINUE WHEN EXISTS (SELECT 1 FROM tickets WHERE ai_example AND title = demo.title);
        INSERT INTO tickets (title, description, status, category, priority, created_by_id, assigned_to_id,
                             created_at, updated_at, resolved_at, version, ai_example)
        VALUES (demo.title, demo.description, 'RESOLVED', demo.category, demo.priority, author, agent,
                now() - interval '30 days', now() - interval '29 days', now() - interval '29 days', 0, true)
        RETURNING id INTO ticket_id;
        INSERT INTO ticket_messages (ticket_id, author_id, body, created_at)
        VALUES (ticket_id, agent, demo.answer, now() - interval '29 days');
    END LOOP;
END $$;
