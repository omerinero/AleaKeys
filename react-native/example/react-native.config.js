const path = require('path');

// The library is the parent folder, not a dependency in node_modules.
module.exports = {
  dependencies: {
    'aleakeys-react-native': { root: path.join(__dirname, '..') },
  },
};
