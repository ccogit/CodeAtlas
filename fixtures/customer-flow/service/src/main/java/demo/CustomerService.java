package demo;

// Minimal annotation and interfaces to exercise conventions without dependencies.
@interface RequestBody {}
interface Repository { void save(CustomerEntity customer); }
interface Audit { void write(String message); }
record BillingContact(String email) {}

class CustomerService {
    Repository repository;
    Audit audit;

    void register(@RequestBody RegisterRequest input) {
        String raw = input.email();
        if (raw == null) return;
        String normalized = normalize(raw);
        CustomerEntity customer = new CustomerEntity();
        customer.setEmail(normalized);
        repository.save(customer);
        audit.write(mask(normalized));
    }

    String normalize(String value) {
        return value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    String mask(String value) {
        return value.substring(0, 1) + "***";
    }
}
