import { insertHeader, escapeHTML } from "./utils.js";

$(document).ready(() => {
  const cartList = $("#cart-list");
  const totalPriceTag = $("#total-cart-price-tag");
  const nonemptyCartDiv = $("#nonempty-cart-div");
  const emptyCartDiv = $("#empty-cart-div");

  insertHeader();

  function updateCartTotalPrice() {
    let totalPrice = 0;
    let cartMovieCount = 0;

    $(".single-movie-total").each(function () {
      cartMovieCount++;
      totalPrice += Number.parseFloat(
        $(this).attr("data-price")
      );
    })

    totalPriceTag.text(totalPrice.toFixed(2));

    if (cartMovieCount === 0) {
      nonemptyCartDiv.addClass("hidden");
      nonemptyCartDiv.removeClass("block");

      emptyCartDiv.removeClass("hidden");
      emptyCartDiv.addClass("flex");
    }
  }

  // Load cart
  jQuery.get("../api/cart", (resultData) => {
    if (!resultData || resultData.length === 0) {
      return;
    }

    nonemptyCartDiv.removeClass("hidden");
    nonemptyCartDiv.addClass("block");

    emptyCartDiv.addClass("hidden");
    emptyCartDiv.removeClass("flex");

    cartList.empty();
    resultData.forEach((cartItem) => {
      const movieId = cartItem.id;
      const singlePrice = Number.parseFloat(cartItem.price);
      const itemAmount = Number.parseInt(cartItem.amount);

      const itemTotal = singlePrice * itemAmount;

      cartList.append(`
        <div class="cart-item group" id="cart-element-${movieId}">
          <div class="space-y-1">
            <p class="font-medium text-lg">${escapeHTML(cartItem.title)}</p>
            <p class="text-sm text-muted-foreground">
              $${singlePrice.toFixed(2)} each
            </p>
          </div>
        
          <div class="flex items-center gap-4 flex-1 justify-end">
            <button
              id="remove-cart-button-${movieId}"
              class="flex text-red-700 transition-opacity opacity-0 group-hover:opacity-100 p-1 text-sm rounded-md hover:bg-red-50"
            >
              <i class="bi bi-trash"></i>
            </button>
            <div
              class="flex items-center gap-2 border border-border rounded-md overflow-clip"
            >
              <button
                id="reduce-cart-button-${movieId}"
                class="border-r border-r-border px-2 hover:bg-neutral-100"
              >
                <i class="bi bi-dash"></i>
              </button>
              <p id="cart-tag-${movieId}" class="mx-2 text-center w-7">${itemAmount}</p>
              <button
                id="increase-cart-button-${movieId}"
                class="border-l border-l-border px-2 hover:bg-neutral-100"
              >
                <i class="bi bi-plus"></i>
              </button>
            </div>
            <p class="font-medium min-w-20 whitespace-nowrap text-end">
              $
              <span id="single-movie-total-${movieId}" class="single-movie-total" data-price="${itemTotal}">
                ${itemTotal.toFixed(2)}
              </span>
            </p>  
          </div>
        </div>`
      );

      const $cartElement = $(`#cart-element-${movieId}`);
      const $cartTag = $(`#cart-tag-${movieId}`);
      const $removeCartButton = $(`#remove-cart-button-${movieId}`);
      const $reduceCartButton = $(`#reduce-cart-button-${movieId}`);
      const $increaseCartButton = $(`#increase-cart-button-${movieId}`);
      const $totalMoviePrice = $(`#single-movie-total-${movieId}`);

      // Sync UI for a single item
      function updateSingleTotal(data) {
        const newAmount = Number.parseInt(data.amount);
        const newSingleTotal = (newAmount * singlePrice).toFixed(2);
        $cartTag.html(newAmount);
        $totalMoviePrice.html(newSingleTotal);
        $totalMoviePrice.attr("data-price", newSingleTotal);

        updateCartTotalPrice();
      }

      // Remove from cart handler
      $removeCartButton.on("click", function () {
        $.post("../api/cart", { movieId, amount: 0 })
          .done(function (_) {
            $cartElement.remove();
            updateCartTotalPrice();
          })
      })

      // Reduce cart handler
      $reduceCartButton.on("click", function () {
        const amount = Number.parseInt($cartTag.html());
        if (amount > 1) {
          $.post("../api/cart", { movieId, amount: amount - 1 })
            .done(updateSingleTotal);
        }
      })

      // Increase cart handler
      $increaseCartButton.on("click", function () {
        const amount = Number.parseInt($cartTag.html());
        $.post("../api/cart", { movieId, amount: amount + 1 })
          .done(updateSingleTotal)
      })
    });

    // Sync UI
    updateCartTotalPrice();
  })
  
})