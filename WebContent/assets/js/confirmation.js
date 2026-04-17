import {insertHeader, escapeHTML} from "./utils.js"

// confirmation.js
$(document).ready(function () {
  insertHeader();

  // Get query parameter `confirmation_id` from URL
  const urlParams = new URLSearchParams(window.location.search);
  const confirmationId = urlParams.get("confirmation_id");

  if (!confirmationId) {
    // No confirmation ID provided -> redirect to cart
    window.location.href = "./checkout.html";
    return;
  }

  // Fetch confirmation details from backend
  $.ajax({
    url: `../api/payment?confirmation_id=${encodeURIComponent(confirmationId)}`,
    method: "GET",
    dataType: "json",
    success: function (data) {
      try {
        // Update sale ID and date
        $("#sale-id-tag").text(`#${confirmationId}`);
        $("#sale-date-tag").text(
          new Date(data.saleDate)
            .toLocaleDateString("en-US", {
              year: "numeric",
              month: "short",
              day: "numeric"
            }));

        // Populate purchased movies
        const $moviesList = $("#movies-purchased-list");
        $moviesList.empty(); // clear placeholder items
        let total = 0;

        data.items.forEach(item => {
          const itemTotal = item.price * item.quantity;
          total += itemTotal;

          const movieHtml = `
              <div class="flex items-center justify-between">
                  <p>
                      ${escapeHTML(item.title)} <span class="text-muted-foreground">x${item.quantity}</span>
                  </p>
                  <p class="font-medium">$${itemTotal.toFixed(2)}</p>
              </div>
          `;
          $moviesList.append(movieHtml);
        });

        // Update total
        $("#order-total-tag").text(total.toFixed(2));
      } catch (err) {
        console.error("Failed to render confirmation:", err);
        window.location.href = "./checkout.html";
      }
    },
    error: function () {
      // Redirect to cart if error occurs
      window.location.href = "./checkout.html";
    }
  });
});

