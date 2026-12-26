package bg.rentgo.companies;

public record CompanyResponse(Long id, String name, String registrationNumber, String address, String phone,
                              boolean active) {

    public static CompanyResponse from(Company c) {
        return new CompanyResponse(c.getId(), c.getName(), c.getRegistrationNumber(), c.getAddress(), c.getPhone(),
                c.isActive());
    }
}
