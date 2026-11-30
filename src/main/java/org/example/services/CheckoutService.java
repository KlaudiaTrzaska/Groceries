package org.example.services;

import org.example.Receipt;
import org.example.data.ClientDao;
import org.example.data.DiscountDao;
import org.example.data.ProductDao;
import org.example.model.Discount;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class CheckoutService {

    private final ProductDao productDao;
    private final DiscountDao discountDao;
    private final LoyaltyService loyaltyService;
    private final CheckoutEventPublisher checkoutEventPublisher;

    public CheckoutService(ProductDao productDao, DiscountDao discountDao, LoyaltyService loyaltyService,
                           CheckoutEventPublisher checkoutEventPublisher) {
        this.productDao = productDao;
        this.discountDao = discountDao;
        this.loyaltyService = loyaltyService;
        this.checkoutEventPublisher = checkoutEventPublisher;
    }


    public Receipt checkout(ArrayList<String> basket, String phoneNumber) {

        Receipt receipt = new Receipt();
        double regularProductsTotal = 0;
        double discountedProductsTotal = 0;

        HashMap<String, Integer> basketMap = createBasketMap(basket);
        receipt.setProductsMap(basketMap);


        for (Map.Entry<String, Integer> product : basketMap.entrySet()) {

            Optional<Discount> discount = discountDao.getDiscountByProductName(product.getKey());
            double price = productDao.getPriceByName(product.getKey()).get();

            if (discount.isEmpty()) {
                regularProductsTotal += price * product.getValue();
            } else {
                discountedProductsTotal += DiscountService.countDiscount(
                        discount.get(),
                        product.getValue(),
                        price);
            }
        }
        receipt.setTotalDiscounts(discountedProductsTotal);
        receipt.setTotalPrice(regularProductsTotal + discountedProductsTotal);

        if (loyaltyService.isClientLoyal(phoneNumber)) {
            loyaltyService.addPointsForClient(phoneNumber, (int) receipt.getTotalPrice());
        }

        checkoutEventPublisher.publishCompletedCheckout(receipt.getTotalPrice());

        return receipt;
    }

    public HashMap<String, Integer> createBasketMap(ArrayList<String> basket) {
        HashMap<String, Integer> basketMap = new HashMap<>();

        for (String product : basket) {
            if (!basketMap.containsKey(product)) {
                basketMap.put(product, 1);
            } else {
                basketMap.replace(product, basketMap.get(product) + 1);
            }
        }
        return basketMap;
    }
}
