const express = require('express');
const path = require('path');
const app = express();

app.use(express.static(path.join(__dirname, 'dist/parcflow-frontend/browser')));

// syntaxe Express 5
app.get('/{*path}', (req, res) => {
  res.sendFile(path.join(__dirname, 'dist/parcflow-frontend/browser/index.html'));
});

const PORT = process.env.PORT || 8080;
app.listen(PORT, () => {
  console.log(`Frontend running on port ${PORT}`);
});