import {insertHeader, escapeHTML} from './utils.js';

$(document).ready(() => {
	insertHeader();

	// Create anchor tags for browse-by-genre section
	// Fetch genre list from server
	$.ajax({
		method: "GET",
		url: "../api/genres",
		success: (resultData) => {
			const genresList = $("#genres-list");
			resultData.forEach((item) => {
				genresList.append(`<a href="./movies.html?genre=${item.name}">${escapeHTML(item.name)}</a>`);
			});
		},
	})

	// Create anchor tags for browse-by-title
	const titleLetters = [
		...Array.from({ length: 10 }, (_, i) => i.toString()),
		...Array.from({ length: 26 }, (_, i) => String.fromCharCode(65 + i)),
		"*",
	];

	const titleLetterList = $("#title-letter-list");
	titleLetters.forEach((letter) => {
		titleLetterList.append(`
    <a href="./movies.html?title_start=${encodeURIComponent(letter)}">${letter}</a>
  `);
	});

	// Handle search form submission
	const searchForm = $("#search-form");
	searchForm.submit(function (e) {
		e.preventDefault();
		window.location = "./movies.html?" + searchForm.serialize();
	});

})
