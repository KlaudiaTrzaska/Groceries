package org.example;


import com.example.prizes.client.Prize;
import com.example.prizes.client.PrizeClient;
import org.example.data.ClientDao;
import org.example.data.DiscountDao;
import org.example.data.ProductDao;
import org.example.exceptions.NoPrizeInInventoryException;
import org.example.exceptions.NotEnoughPointsForPrizeException;
import org.example.exceptions.PrizeOutOfStockException;
import org.example.model.Client;
import org.example.model.Discount;
import org.example.model.DiscountTypes;
import org.example.services.CheckoutEventPublisher;
import org.example.services.CheckoutService;
import org.example.services.LoyaltyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;


import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CheckoutServiceTest {

    @InjectMocks
    CheckoutService service;
    @InjectMocks
    Printer printer;
    @Mock
    ProductDao productDao;
    @Mock
    DiscountDao discountDao;
    @Mock
    LoyaltyService loyaltyService;
    @Mock
    CheckoutEventPublisher checkoutEventPublisher;
    @InjectMocks
    LoyaltyService loyaltyServiceForTests;
    @Mock
    ClientDao clientDao;
    @Mock
    PrizeClient prizeClient;

    Discount butterDiscount;
    Discount tomatoDiscount;

    @BeforeEach
    public void init() {
        tomatoDiscount = new Discount();
        tomatoDiscount.setProductName("tomato");
        tomatoDiscount.setDiscountTypes(DiscountTypes.gratis);
        tomatoDiscount.setThreshold(5);
        tomatoDiscount.setDiscount(1.);

        butterDiscount = new Discount();
        butterDiscount.setProductName("butter");
        butterDiscount.setDiscountTypes(DiscountTypes.percentage);
        butterDiscount.setThreshold(3);
        butterDiscount.setDiscount(0.2);
    }

    @ParameterizedTest
    @MethodSource("basketToCheckButterDiscount")
    public void testDiscountForButters(List<String> products, double expectedPrice) {
        lenient().when(discountDao.getDiscountByProductName("butter")).thenReturn(Optional.of(butterDiscount));
        lenient().when(productDao.getPriceByName("butter")).thenReturn(Optional.of(10.0));
        lenient().when(loyaltyService.isClientLoyal(anyString())).thenReturn(false);

        Receipt receipt = service.checkout(new ArrayList<>(products), "");
        assertEquals(expectedPrice, receipt.totalPrice);
        verify(discountDao, times(1))
                .getDiscountByProductName("butter");
        verify(checkoutEventPublisher).publishCompletedCheckout(expectedPrice);
        printer.printAReceipt(receipt);
    }

    private static Stream<Arguments> basketToCheckButterDiscount() {
        return Stream.of(
                Arguments.of(Arrays.asList(
                        "butter",
                        "butter"), 20.0),
                Arguments.of(Arrays.asList(
                        "butter",
                        "butter",
                        "butter"), 24.0),
                Arguments.of(Arrays.asList(
                        "butter"), 10.0)
        );
    }


    @ParameterizedTest
    @MethodSource("productsAndPricesProvider")
    public void testProductsInBasket(List<String> products, double expectedPrice) {
        lenient().when(productDao.getPriceByName("butter")).thenReturn(Optional.of(10.0));
        lenient().when(productDao.getPriceByName("coke")).thenReturn(Optional.of(3.2));
        lenient().when(productDao.getPriceByName("yogurt")).thenReturn(Optional.of(2.5));
        lenient().when(productDao.getPriceByName("water")).thenReturn(Optional.of(3.0));
        lenient().when(productDao.getPriceByName("chocolate bar")).thenReturn(Optional.of(4.2));
        lenient().when(productDao.getPriceByName("bread")).thenReturn(Optional.of(6.5));
        lenient().when(productDao.getPriceByName("tomato")).thenReturn(Optional.of(2.0));
        Receipt receipt = service.checkout(new ArrayList<>(products), "");
        assertEquals(expectedPrice, receipt.totalPrice);
        printer.printAReceipt(receipt);
    }


    private static Stream<Arguments> productsAndPricesProvider() {
        return Stream.of(
                Arguments.of(Arrays.asList(
                        "yogurt",
                        "coke"), 5.7),
                Arguments.of(Arrays.asList(
                        "yogurt",
                        "yogurt"), 5.0),
                Arguments.of(Arrays.asList(
                        "water",
                        "water",
                        "water",
                        "water",
                        "water"), 15),
                Arguments.of(Arrays.asList(
                        "water",
                        "bread",
                        "butter",
                        "tomato",
                        "yogurt",
                        "coke",
                        "chocolate bar"
                ), 31.4)
        );
    }

    @ParameterizedTest
    @MethodSource("basketToCheckTomatoDiscount")
    public void testDiscountForTomatoes(List<String> products, double expectedPrice) {
        lenient().when(discountDao.getDiscountByProductName("tomato")).thenReturn(Optional.of(tomatoDiscount));
        lenient().when(productDao.getPriceByName("tomato")).thenReturn(Optional.of(2.0));
        Receipt receipt = service.checkout(new ArrayList<>(products), "");
        assertEquals(expectedPrice, receipt.totalPrice);
        printer.printAReceipt(receipt);
    }

    private static Stream<Arguments> basketToCheckTomatoDiscount() {
        return Stream.of(
                Arguments.of(Arrays.asList(
                        "tomato",
                        "tomato",
                        "tomato",
                        "tomato",
                        "tomato"), 8.0),
                Arguments.of(Arrays.asList(
                        "tomato",
                        "tomato",
                        "tomato",
                        "tomato"), 8.0));
    }

    @Test
    public void testIsClientLoyal_True() {
        when(clientDao.getClientByPhoneNumber("123")).thenReturn(Optional.of(new Client()));

        boolean result = loyaltyServiceForTests.isClientLoyal("123");

        assertTrue(result);
    }

    @Test
    public void testIsClientLoyal_False() {
        when(clientDao.getClientByPhoneNumber("123")).thenReturn(Optional.empty());

        boolean result = loyaltyServiceForTests.isClientLoyal("123");

        assertFalse(result);
    }

    @ParameterizedTest
    @MethodSource("pointsProvider")
    public void testAddPointsForClient(int currentPoints, double basketPrice, int expectedPoints) {
        when(clientDao.getPointsByPhoneNumber("123")).thenReturn(Optional.of(currentPoints));

        loyaltyServiceForTests.addPointsForClient("123", (int) basketPrice);

        verify(clientDao).updatePointsByPhoneNumber("123", expectedPoints);
    }

    private static Stream<Arguments> pointsProvider() {
        return Stream.of(
                Arguments.of(0, 10.5, 10),
                Arguments.of(5, 20.0, 25),
                Arguments.of(10, 15.7, 25)
        );
    }

    @Test
    public void testGetPrizeForClient() {
        when(prizeClient.getPrizes()).thenReturn(List.of(new Prize("mug", 10)));
        when(clientDao.getPointsByPhoneNumber("123")).thenReturn(Optional.of(15));

        String result = loyaltyServiceForTests.getPrizeForClient("123", "mug");

        assertEquals("Client received mug", result);
    }

    @Test
    public void testGetPrizeForClient_NoPrizeInInventory() {
        when(prizeClient.getPrizes()).thenReturn(List.of(new Prize("mug", 10)));
        when(clientDao.getPointsByPhoneNumber("123")).thenReturn(Optional.of(15));

        assertThrows(NoPrizeInInventoryException.class,
                () -> loyaltyServiceForTests.getPrizeForClient("123", "bag"));
    }

    @Test
    public void testGetPrizeForClient_NotEnoughPoints() {
        when(prizeClient.getPrizes()).thenReturn(List.of(new Prize("mug", 10)));
        when(clientDao.getPointsByPhoneNumber("123")).thenReturn(Optional.of(5));

        assertThrows(NotEnoughPointsForPrizeException.class,
                () -> loyaltyServiceForTests.getPrizeForClient("123", "mug"));
    }

    @Test
    public void testGetPrizeForClient_PrizeOutOfStock() {
        when(prizeClient.getPrizes()).thenReturn(List.of(new Prize("mug", 10)));
        when(clientDao.getPointsByPhoneNumber("123")).thenReturn(Optional.of(15));
        when(prizeClient.takePrize("mug")).thenThrow(new HttpClientErrorException(HttpStatus.CONFLICT));

        assertThrows(PrizeOutOfStockException.class,
                () -> loyaltyServiceForTests.getPrizeForClient("123", "mug"));
    }

    @Test
    public void testCheckoutAddsPointsForLoyalClient() {

        when(productDao.getPriceByName("milk"))
                .thenReturn(Optional.of(25.75));

        when(discountDao.getDiscountByProductName("milk"))
                .thenReturn(Optional.empty());

        when(loyaltyService.isClientLoyal("123"))
                .thenReturn(true);

        Receipt receipt = service.checkout(
                new ArrayList<>(List.of("milk")),
                "123"
        );

        assertEquals(25.75, receipt.getTotalPrice());

        verify(loyaltyService)
                .addPointsForClient("123", 25);
    }

    @Test
    public void testCheckoutDoesNotAddPointsForNonLoyalClient() {

        when(productDao.getPriceByName("milk"))
                .thenReturn(Optional.of(25.75));

        when(discountDao.getDiscountByProductName("milk"))
                .thenReturn(Optional.empty());

        when(loyaltyService.isClientLoyal("123"))
                .thenReturn(false);

        Receipt receipt = service.checkout(
                new ArrayList<>(List.of("milk")),
                "123"
        );

        assertEquals(25.75, receipt.getTotalPrice());

        verify(loyaltyService, never())
                .addPointsForClient(anyString(), anyInt());
    }

    @Test
    public void testCheckoutPublishesEventForNonLoyalClient() {

        when(productDao.getPriceByName("milk"))
                .thenReturn(Optional.of(25.75));

        when(discountDao.getDiscountByProductName("milk"))
                .thenReturn(Optional.empty());

        when(loyaltyService.isClientLoyal("123"))
                .thenReturn(false);

        service.checkout(
                new ArrayList<>(List.of("milk")),
                "123"
        );

        verify(checkoutEventPublisher)
                .publishCompletedCheckout(25.75);
    }

    @Test
    public void testCheckoutWithEmptyBasket() {

        Receipt receipt = service.checkout(
                new ArrayList<>(),
                ""
        );

        assertEquals(0.0, receipt.getTotalPrice());
        assertTrue(receipt.getProductsMap().isEmpty());

        verify(checkoutEventPublisher)
                .publishCompletedCheckout(0.0);

        verify(loyaltyService, never())
                .addPointsForClient(anyString(), anyInt());
    }

    @Test
    public void testCheckoutCountsRepeatedProducts() {

        when(productDao.getPriceByName("milk"))
                .thenReturn(Optional.of(5.0));

        when(discountDao.getDiscountByProductName("milk"))
                .thenReturn(Optional.empty());

        Receipt receipt = service.checkout(
                new ArrayList<>(List.of("milk", "milk", "milk")),
                ""
        );

        assertEquals(15.0, receipt.getTotalPrice());
        assertEquals(3, receipt.getProductsMap().get("milk"));
    }
}
