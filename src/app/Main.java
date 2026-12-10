package app;

import Repository.Repository;
import Repository.RepositoryFactory;
import Service.ComunityService;
import Service.FriendshipService;
import Service.UserService;
import domain.Exceptions.RepositoryException;
import domain.Exceptions.ServiceException;
import domain.Friendship;
import domain.User;
import domain.Validation.FriendshipValidator;
import domain.Validation.UserValidator;
import domain.Validation.ValidationException;
import domain.Validation.Validator;
import ui.ConsoleUI;

public class Main {
    public static void main(String[] args) {
        try {
            RepositoryFactory factory = RepositoryFactory.getInstance();
            Validator<User> baseUserValidator = new UserValidator();
            Validator<User> capitalLetterValidator = user -> {
                if (user.getFirstName() != null && !user.getFirstName().isEmpty()) {
                    if (!Character.isUpperCase(user.getFirstName().charAt(0))) {
                        throw new ValidationException("First name must start with an uppercase letter!");
                    }
                }
            };

            Validator<User> combinedUserValidator = baseUserValidator.andThen(capitalLetterValidator);
            Validator<Friendship> friendshipValidator = new FriendshipValidator();

            Repository<Long, User> userRepository = factory.createUserRepository(combinedUserValidator);
            Repository<Long, Friendship> friendshipRepository = factory.createFriendshipRepository(friendshipValidator);

            UserService userService = new UserService(userRepository, friendshipRepository);
            FriendshipService friendshipService = new FriendshipService(userRepository, friendshipRepository);
            ComunityService communityService = new ComunityService(userService, friendshipService);

            int pageSize = factory.getPageSize();

            ConsoleUI console = new ConsoleUI(userService, friendshipService, communityService, pageSize);
            console.start();
        } catch (RepositoryException | ServiceException | ValidationException | IllegalArgumentException e) {
            System.out.println("Application error: " + e.getMessage());
        }
    }
}