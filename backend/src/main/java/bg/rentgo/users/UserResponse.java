package bg.rentgo.users;

public record UserResponse(Long id, String username, String fullName, Role role, Long companyId, String companyName,
                           boolean active) {

    public static UserResponse from(AppUser u) {
        var company = u.getCompany();
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getRole(),
                company == null ? null : company.getId(), company == null ? null : company.getName(), u.isActive());
    }
}
