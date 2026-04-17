import {insertHeader} from "./utils.js"

$(document).ready(() => {
  insertHeader();

  const submitButton = $("#place-order-button");
  const paymentForm = $("#payment-form");

  const itemTotalTag = $("#item-total-tag");
  const itemCountTag = $("#item-count-tag");
  const paymentTotalTag = $("#place-order-total-tag");

  $.get("../api/cart")
    .done((e) => {
      if (!e || e.length === 0) {
        window.location.href = "./checkout.html";
      }

      let totalItemCount = 0;
      let totalPrice = 0;
      e.forEach((entry) => {
        const entryAmount = Number.parseInt(entry.amount);
        const entryPrice = Number.parseFloat(entry.price);
        totalItemCount += entryAmount;
        totalPrice += entryPrice * entryAmount;
      })

      itemTotalTag.text(totalPrice.toFixed(2));
      paymentTotalTag.text(totalPrice.toFixed(2));
      itemCountTag.text(`${totalItemCount} item${totalItemCount > 1 && "s"}`);

    })
    .fail((e) => {
      console.error("Failed to load cart:", e);
    })



  submitButton.click((e) => {
    e.preventDefault();
    submitButton.attr("disabled", true);
    jQuery.post("../api/payment", paymentForm.serialize())
      .done((e) => {
        window.location.href = `./confirmation.html?confirmation_id=${encodeURIComponent(e.groupId)}`;
      })
      .fail((e) => {
        if (e.status === 400) {
          alert("Invalid payment information. Please try again.");
        } else (
          alert("An error occurred. Please try again later.")
        )
      })
      .always(() => {
        submitButton.attr("disabled", false);
      })
    ;

  })

})