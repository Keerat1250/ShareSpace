import io.javalin.http.Context;
import io.javalin.http.UploadedFile;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Browsing the catalogue and, for owners, managing their resources. */
public final class ResourceRoutes {
    private ResourceRoutes() {
    }

    /** Public. Optional query values: search, category, availableOnly, sort. */
    public static void list(Context ctx) throws SQLException {
        String search = ctx.queryParam("search");
        Resource.Category category = parseCategory(ctx.queryParam("category"));
        boolean availableOnly = "true".equalsIgnoreCase(ctx.queryParam("availableOnly"));
        String sort = ctx.queryParam("sort");

        List<Resource> found;
        if (search != null && !search.isBlank()) {
            found = Resource.search(search);
        } else if (category != null) {
            found = Resource.findByCategory(category);
        } else if (availableOnly) {
            found = Resource.findAvailable();
        } else {
            found = Resource.findAll();
        }

        // Apply whichever filters the query above did not already cover.
        found = found.stream()
                .filter(r -> category == null || r.getCategory() == category)
                .filter(r -> !availableOnly || r.isAvailable())
                .toList();

        if ("name".equals(sort)) found = Resource.sortByName(found);
        else if ("price".equals(sort)) found = Resource.sortByPrice(found);
        else if ("availability".equals(sort)) found = Resource.sortByAvailability(found);

        ctx.json(Views.resources(found));
    }

    public static void get(Context ctx) throws SQLException {
        ctx.json(Views.resource(findOr404(ctx.pathParam("id"))));
    }

    public static void eligibility(Context ctx) throws SQLException {
        Student student = Auth.requireStudent(ctx);
        Resource resource = findOr404(ctx.pathParam("id"));
        ctx.json(Map.of("available", resource.isAvailable(), "eligible", resource.isEligible(student)));
    }

    // ----- Owner actions -----

    public static void mine(Context ctx) throws SQLException {
        Owner owner = Auth.requireOwner(ctx);
        ctx.json(Views.resources(Resource.findByOwner(owner.getUserId())));
    }

    /** Takes plain JSON, or a form with the same JSON as "details" and a photo as "image". */
    public static void create(Context ctx) throws SQLException, InvalidResourceException, IOException {
        Owner owner = Auth.requireOwner(ctx);
        Input in;
        UploadedFile image = null;
        if (ctx.isMultipartFormData()) {
            String details = ctx.formParam("details");
            in = Input.parse(details == null ? "" : details);
            image = ctx.uploadedFile("image");
        } else {
            in = Input.of(ctx);
        }

        // Check every detail before the photo is written to disk.
        Resource.Category category = parseCategory(in.text("category", "Category", 50));
        String name = in.text("name", "Resource name", 150);
        String description = in.text("description", "Description", 2000);
        int totalQuantity = in.wholeNumber("totalQuantity", "Total quantity", 1, 500);
        String location = in.text("location", "Location", 150);
        double pricePerDay = in.amount("pricePerDay", "Daily fee", 50000);

        String imageFilename = image == null ? null : ImageStore.save(image);
        Resource created;
        try {
            created = Resource.addResource(name, category, description, owner.getUserId(),
                    totalQuantity, location, pricePerDay, imageFilename);
        } catch (InvalidResourceException | RuntimeException e) {
            ImageStore.delete(imageFilename); // no resource was added, so no photo is kept
            throw e;
        }
        ctx.status(201).json(Views.resource(created));
    }

    public static void updateDetails(Context ctx) throws SQLException, InvalidResourceException {
        Resource resource = ownedResource(ctx);
        Input in = Input.of(ctx);
        Resource.updateDetails(
                resource.getResourceId(),
                in.text("description", "Description", 2000),
                in.text("location", "Location", 150),
                in.amount("pricePerDay", "Daily fee", 50000));
        ctx.json(Views.resource(findOr404(resource.getResourceId())));
    }

    public static void updateQuantity(Context ctx) throws SQLException, InvalidResourceException {
        Resource resource = ownedResource(ctx);
        int total = Input.of(ctx).wholeNumber("totalQuantity", "Total quantity", 0, 500);
        Resource.updateQuantity(resource.getResourceId(), total);
        ctx.json(Views.resource(findOr404(resource.getResourceId())));
    }

    public static void delete(Context ctx) throws SQLException, InvalidResourceException {
        Resource resource = ownedResource(ctx);
        Resource.deleteResource(resource.getResourceId());
        ImageStore.delete(resource.getImageFilename());
        ctx.status(204);
    }

    /**
     * The backend update and delete methods do not check who owns the resource
     * (the console menu does it), so the API must check before calling them.
     */
    private static Resource ownedResource(Context ctx) throws SQLException {
        Owner owner = Auth.requireOwner(ctx);
        Resource resource = Resource.findById(ctx.pathParam("id"));
        if (resource == null || !resource.getOwnerId().equalsIgnoreCase(owner.getUserId())) {
            throw new ApiException(404, "Resource not found or not owned by you.");
        }
        return resource;
    }

    // ----- Helpers -----

    static Resource findOr404(String resourceId) throws SQLException {
        Resource resource = Resource.findById(resourceId);
        if (resource == null) {
            throw new ApiException(404, "Resource not found.");
        }
        return resource;
    }

    static Resource.Category parseCategory(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Resource.Category.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "Unknown category: " + value);
        }
    }
}
