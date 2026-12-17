package demo;
@interface Table { String name(); }
@interface Column { String name(); }

@Table(name="customers")
public class CustomerEntity {
    @Column(name="email_address")
    private String email;
    public void setEmail(String value) { this.email = value; }
}
