const { randomBytes } = require('node:crypto');
const { sequelize, users } = require('../models');
const { encoding, hashPassword, validPassword } = require('../lib/passwords');

async function manage() {
    const [command, username] = process.argv.slice(2);
    if (command === 'disable-legacy') {
        const legacyUsers = await users.findAll({ attributes: ['id', 'password'] });
        let changed = 0;
        for (const user of legacyUsers) {
            if (encoding.test(user.password)) continue;
            const [updated] = await users.update({ password: await hashPassword(randomBytes(32).toString('hex')) }, {
                where: { id: user.id, password: user.password }
            });
            changed += updated;
        }
        console.log(`Disabled legacy credentials for ${changed} accounts.`);
        return;
    }
    if (command === 'promote' && username) {
        const [updated] = await users.update({ is_admin: true }, { where: { username } });
        if (!updated) throw new Error('Specified user not found.');
        console.log('Administrator role assigned.');
        return;
    }
    if (command === 'reset' && username && validPassword(process.env.BANK_NEW_PASSWORD)) {
        const [updated] = await users.update({ password: await hashPassword(process.env.BANK_NEW_PASSWORD) }, {
            where: { username }
        });
        if (!updated) throw new Error('Specified user not found.');
        console.log('Password updated.');
        return;
    }
    throw new Error('Use disable-legacy, promote USER, or reset USER with BANK_NEW_PASSWORD set (minimum 12 characters).');
}

manage().catch((error) => {
    console.error(error.name === 'Error' ? error.message : 'Account operation failed.');
    process.exitCode = 1;
}).finally(() => sequelize.close());
