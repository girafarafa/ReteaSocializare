package domain.Validation;

import domain.FriendRequest;

/**
 * Validates {@link FriendRequest} entities before persistence.
 */
public class FriendRequestValidator implements Validator<FriendRequest> {
    @Override
    public void validate(FriendRequest entity) throws ValidationException {
        String errors = "";
        if (entity.getFrom() == null || entity.getFrom().getID() == null) {
            errors += "Sender user cannot be null!\n";
        }
        if (entity.getTo() == null || entity.getTo().getID() == null) {
            errors += "Receiver user cannot be null!\n";
        }
        if (entity.getFrom() != null && entity.getTo() != null
                && entity.getFrom().getID() != null
                && entity.getFrom().getID().equals(entity.getTo().getID())) {
            errors += "Cannot send a friend request to yourself!\n";
        }
        if (entity.getStatus() == null) {
            errors += "Friend request status cannot be null!\n";
        }
        if (entity.getDate() == null) {
            errors += "Friend request date cannot be null!\n";
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}