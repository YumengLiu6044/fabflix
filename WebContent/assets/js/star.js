import {insertHeader, escapeHTML} from './utils.js';

$(document).ready(function(){
  // Setup header
  insertHeader();

  const starName = $('#star-name-tag');
  const starInitial = $('#star-initials-tag');
  const birthYear = $('#star-birth-year-tag');
  const movieList = $('#movie-list');

  const backButton = $('#back-button');

  // Insert href to the back button
  const searchString = window.location.search;
  const urlParams = new URLSearchParams(searchString);
  const starId = urlParams.get("starId");
  const referrer = urlParams.get("referrer");
  if (referrer !== null && referrer.length > 0)
    backButton.attr("href", referrer);

  // Redirect on invalid parameter
  if (!starId) {
    console.error(
      "Star ID not found in URL parameters. Returning to home page.",
    );
    window.location.href = "./index.html";
  }

  function handleSuccess(resultData) {
    // Insert star initials
    const initials = resultData.name
      .split(" ")
      .slice(0, 2)
      .map((word) => word[0].toUpperCase())
      .join("");

    starInitial.text(initials);

    // Insert star name
    starName.text(resultData.name);

    // Insert birth year
    birthYear.text(resultData.birthYear || 'N/A');

    // Insert movies
    movieList.empty();
    const sortedList = (resultData.movie_list ?? []).sort((a, b) => {
      if (a.year !== b.year) {
        return b.year - a.year;
      }
      return b.title.localeCompare(a.title);
    });

    sortedList.forEach(movie => {
      movieList.append(`
        <a
          href="./movie.html?movieId=${movie.id}&referrer=${referrer ?? ""}"
          class="card p-4 bg-background flex justify-between items-center hover:border-logo hover:bg-blue-50 transition-colors"
        >
          <div>
            <p>${escapeHTML(movie.title)}</p>
            <p class="text-sm text-muted-foreground">
              <span>${escapeHTML(movie.year)}</span> · Directed by
              <span>${escapeHTML(movie.director)}</span>
            </p>
          </div>
        </a>
      `)
    })

  }

  jQuery.ajax({
    url: "../api/star/" + starId,
    method: "GET",
    success: handleSuccess
  })

})