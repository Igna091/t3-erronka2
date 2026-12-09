module.exports = function positiveInteger(value) {
    if (typeof value === 'string' && /^[0-9]{1,10}$/.test(value)) value = Number(value);
    return Number.isInteger(value) && value > 0 && value <= 2147483647 ? value : null;
};
