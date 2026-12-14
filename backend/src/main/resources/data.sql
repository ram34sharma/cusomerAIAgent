-- Seed data. IDs are generated; ticket numbers follow TCK-(1000 + id).
INSERT INTO tickets (ticket_number, subject, description, status, priority, created_at, updated_at) VALUES
 ('TCK-1001', 'Cannot log in after password change', 'Since changing my password yesterday the login page says invalid credentials.', 'RESOLVED', 'HIGH', DATEADD('DAY', -6, CURRENT_TIMESTAMP), DATEADD('DAY', -4, CURRENT_TIMESTAMP)),
 ('TCK-1002', 'Invoice PDF shows wrong currency', 'Invoices for my EU customers show USD instead of EUR.', 'IN_PROGRESS', 'MEDIUM', DATEADD('DAY', -3, CURRENT_TIMESTAMP), DATEADD('DAY', -1, CURRENT_TIMESTAMP)),
 ('TCK-1003', 'Dark mode request', 'Please add a dark mode to the dashboard.', 'OPEN', 'LOW', DATEADD('DAY', -1, CURRENT_TIMESTAMP), DATEADD('DAY', -1, CURRENT_TIMESTAMP));

INSERT INTO faqs (question, answer, keywords, category) VALUES
 ('How do I reset my password?', 'Go to the login page and click "Forgot password". Enter your account email and we will send a reset link that is valid for 30 minutes. Check your spam folder if it does not arrive.', 'password reset forgot login credentials', 'ACCOUNT'),
 ('How do I enable two-factor authentication?', 'Open Settings > Security and click "Enable 2FA". Scan the QR code with an authenticator app such as Google Authenticator and enter the 6-digit code to finish.', '2fa two factor authentication security otp', 'ACCOUNT'),
 ('How do I export invoices to PDF?', 'Open Billing > Invoices, select one or more invoices and click "Export PDF". Large exports (over 50 invoices) are emailed to you as a ZIP file.', 'export pdf invoice invoices download', 'BILLING'),
 ('How do I change my billing currency?', 'Billing currency is set per customer under Customers > Edit > Billing currency. Existing invoices keep their original currency.', 'currency billing eur usd invoice', 'BILLING'),
 ('How do I cancel my subscription?', 'Account owners can cancel under Settings > Subscription > Cancel plan. Your data stays available until the end of the paid period.', 'cancel subscription plan downgrade', 'BILLING'),
 ('What are your support hours?', 'Our human support team works Monday to Friday, 08:00-18:00 CET. The AI assistant is available 24/7 and can create tickets for the team.', 'support hours contact phone team', 'GENERAL'),
 ('How do I invite a team member?', 'Go to Settings > Team and click "Invite". Enter their email and choose a role (Admin, Editor or Viewer). Invitations expire after 7 days.', 'invite team member user role add colleague', 'ACCOUNT');
