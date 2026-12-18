USE eventplanner;

DROP TABLE IF EXISTS payments, orders, cancellation_terms, price_quotes, chat_messages, negotiations;
CREATE TABLE negotiations (
	vendor_id   INT   NOT NULL,
	id INT  AUTO_INCREMENT PRIMARY KEY,
	event_id INT NOT NULL,
	status ENUM('OPEN', 'AGREED', 'ENDED_NO_DEAL') NOT NULL DEFAULT 'OPEN',
    FOREIGN KEY (vendor_id) REFERENCES vendors(id)
);

CREATE TABLE chat_messages(
	id INT  AUTO_INCREMENT PRIMARY KEY,
	negotiation_id INT NOT NULL,
	sender_id INT NOT NULL,
	content TEXT NOT NULL,
	sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
	FOREIGN KEY (negotiation_id) REFERENCES negotiations(id)
	);
CREATE TABLE price_quotes(
	id INT  AUTO_INCREMENT PRIMARY KEY,
	negotiation_id INT NOT NULL,
	version INT NOT NULL,
	service_type ENUM('EVENT_HALL', 'DJ', 'CATERING', 'PHOTOGRAPHER', 'FLORIST') NOT NULL,
	service_date DATE NOT NULL,
	start_time TIME NOT NULL,
	end_time TIME NOT NULL,
	price DECIMAL(10,2) NOT NULL,
	discount_percent DECIMAL(5,2) NOT NULL DEFAULT 0,
	deposit_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
	deposit_deadline DATE,
	FOREIGN KEY (negotiation_id) REFERENCES negotiations(id)
	);
CREATE TABLE cancellation_terms(
	id INT  AUTO_INCREMENT PRIMARY KEY,
	quote_id INT NOT NULL,
	days_before INT NOT NULL,
	fee_percent DECIMAL(5,2) NOT NULL,
	FOREIGN KEY (quote_id) REFERENCES price_quotes(id)
	);
CREATE TABLE orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    quote_id INT NOT NULL UNIQUE,
    vendor_id INT NOT NULL,
    event_id INT NOT NULL,
    customer_id INT NOT NULL,
    status ENUM('PENDING_DEPOSIT', 'CLOSED', 'EXPIRED', 'CANCELLED', 'DELIVERED', 'NOT_DELIVERED')
        NOT NULL DEFAULT 'PENDING_DEPOSIT',
    closed_at DATETIME,
    commission_rate DECIMAL(5,2) NOT NULL DEFAULT 0,
    cancel_reason ENUM('VENDOR_DISSATISFACTION', 'CHANGE_OF_PLANS', 'EVENT_CANCELLED', 'VENDOR_BLOCKED', 'OTHER'),
    cancellation_fee DECIMAL(10,2) NOT NULL DEFAULT 0,
    FOREIGN KEY (quote_id) REFERENCES price_quotes(id),
    FOREIGN KEY (vendor_id) REFERENCES vendors(id)
);

CREATE TABLE payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    refund BOOLEAN NOT NULL DEFAULT FALSE,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(id)
);

	
	 
	
