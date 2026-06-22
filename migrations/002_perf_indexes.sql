-- migrations/002_perf_indexes.sql
-- Run with: mysql -u <user> -p <database> < migrations/002_perf_indexes.sql
--
-- The single-column idx_credit_gaps_customer_id index (001_init.sql) lets
-- MySQL find a customer's rows quickly, but CreditGapRepository's
-- findByCustomerIdOrderByCreatedAtDesc still has to sort those rows in a
-- separate step. A composite index on (customer_id, created_at) lets MySQL
-- read rows already in the needed order straight off the index, which is
-- what GET /customers/:id/credit-profile and the improvement-summary
-- endpoint both call on every request.

CREATE INDEX idx_credit_gaps_customer_created ON credit_gaps(customer_id, created_at DESC);
