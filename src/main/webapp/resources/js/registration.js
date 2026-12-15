(function () {
	'use strict';

	const buttons = document.querySelectorAll('.registration-wait');
	if (!buttons.length) return;

	// Count page loading time too, even when other scripts delay this one.
	const navigation = performance.getEntriesByType('navigation')[0];
	const loadedFor = navigation && navigation.responseStart
		? Math.floor(performance.now() - navigation.responseStart) : 0;
	const received = Date.now() - loadedFor;
	const timers = [];
	let active = null;
	let refreshTimer;

	function positionTip() {
		if (!active) return;
		const rect = active.getBoundingClientRect();
		const tip = active.querySelector('.registration-tip');
		const center = rect.left + rect.width / 2;
		const edge = tip.offsetWidth / 2 + 12;
		const target = Math.max(edge, Math.min(center, document.documentElement.clientWidth - edge));
		tip.style.setProperty('--tip-offset', (target - center) + 'px');
	}

	function closeTip() {
		if (active) active.classList.remove('is-visible');
		active = null;
	}

	function showTip(button) {
		if (active !== button) closeTip();
		active = button;
		button.classList.add('is-visible');
		positionTip();
	}

	function twoDigits(n) {
		return String(n).padStart(2, '0');
	}

	function tick() {
		clearTimeout(refreshTimer);
		if (document.hidden) return;
		const elapsed = Date.now() - received;
		let next = 1000;
		for (const timer of timers) {
			const remaining = timer.delay - elapsed;
			if (remaining <= 0) {
				// A fresh GET lets the server recheck the dates before offering registration.
				window.location.reload();
				return;
			}
			const seconds = Math.ceil(remaining / 1000);
			timer.output.textContent = [
				Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60
			].map(twoDigits).join(':');
			next = Math.min(next, remaining % 1000 || 1000);
		}
		refreshTimer = setTimeout(tick, next);
	}

	buttons.forEach(function (button) {
		const delay = Number(button.dataset.openMs) - Number(button.dataset.serverMs);
		if (!Number.isFinite(delay)) return;
		button.dataset.enhanced = 'true';
		timers.push({ delay: delay, output: button.querySelector('.registration-timer') });
		button.addEventListener('pointerenter', function (event) {
			if (event.pointerType === 'mouse') showTip(button);
		});
		button.addEventListener('pointerleave', function (event) {
			if (event.pointerType === 'mouse' && active === button) closeTip();
		});
		button.addEventListener('focus', function () { showTip(button); });
		button.addEventListener('blur', function () { if (active === button) closeTip(); });
		button.addEventListener('click', function () { showTip(button); });
	});

	document.addEventListener('pointerdown', function (event) {
		if (active && !active.contains(event.target)) closeTip();
	});
	document.addEventListener('keydown', function (event) {
		if (event.key === 'Escape') closeTip();
	});
	window.addEventListener('resize', positionTip);
	if (timers.length) {
		document.addEventListener('visibilitychange', tick);
		window.addEventListener('pageshow', tick);
		tick();
	}
}());
